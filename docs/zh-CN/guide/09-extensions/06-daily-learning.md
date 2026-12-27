# 事件去重与学习日报

[上一课](./05-event-ingestion.md)把 e1 的时间统一成了 `2026-01-01T16:15:00Z`。上海的学习者实际在 1 月 2 日零点十五分产生这条记录。做日报时，先确定按哪个地区的日期记账。

## 比较两个时区

在仓库根目录用 JDK 21 执行：

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
daily=io.github.javamastery.exercises.data.DailyLearning
java -cp "$module/solution/target/classes" "$daily" Asia/Shanghai < "$module/events.tsv"
java -cp "$module/solution/target/classes" "$daily" UTC < "$module/events.tsv"
```

上海日报应得到：

| 日期 | 课程 | 事件数 | 分钟 |
| --- | --- | ---: | ---: |
| 2026-01-02 | JAVA-BASICS | 2 | 105 |
| 2026-01-02 | JAVA-CORE | 1 | 60 |

UTC 日报两行都归入 1 月 1 日，总分钟数不变。程序用 `instant.atZone(zone).toLocalDate()` 确定日期，不依赖机器默认时区。所有分钟归入事件时间所在日期，不拆分跨午夜的时长。

## 同一条记录来了两次

先在整批数据上按 event_id 查重，再按业务日期和课程分组。把重复检查放到分组内部，会漏掉同一编号被改到另一天或另一门课的情况。

- 首次出现：保留事件，累加次数和分钟。
- 再次出现且归一化后的事件相等：只增加 duplicates。两个不同偏移量可以表示同一瞬间。
- 同一编号对应不同时间、课程或分钟数：中止整批，不输出日报。导入器判定的格式坏行仍单独计入 rejected。

在 Bash 中模拟重复投递第一条数据：

```bash
{ cat "$module/events.tsv"; sed -n '2p' "$module/events.tsv"; } |
  java -cp "$module/solution/target/classes" "$daily" Asia/Shanghai
```

报表不变，标准错误显示 `duplicates=1 rejected=2`。六行数据可核对为三条有效唯一事件、一条重复和两条坏行。

## 动手练习

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)的 starter 中完成 EventImport，再实现 DailyLearning.summarize。用 HashMap 保存首次事件，用 TreeMap 按日期和课程编号排序，批次成功结束后再返回结果。解除 DailyLearningTest 的禁用标记：

```bash
mvn -B -pl exercises/extensions/data/starter -Dtest=DailyLearningTest test
```

检查午夜前一秒和午夜整点、乱序输入、重复投递和编号冲突。去重表需要随唯一事件数增长的内存，且进程退出后不会保留。这不是跨批次的持久化去重。
