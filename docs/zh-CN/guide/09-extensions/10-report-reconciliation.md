# 学习日报逐项对账

[批次清单](./09-batch-manifest.md)能发现缺文件、行数变化和坏行超标。如果基础课多算一分钟，核心课恰好少算一分钟，行数和总时长都不会变化。这时要核对每门课每天的结果。

## 独立列出预期

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)中的 control.tsv 由样例事件手算得到，按上海时区统计。先排除零分钟和非法日期，再去掉重复的 e1：

| 业务日期 | 课程 | 唯一事件 | 预期分钟 |
| --- | --- | --- | --- |
| 2026-01-02 | JAVA-CORE | e5、e6 | 60 + 15 = 75 |
| 2026-01-02 | JAVA-BASICS | e1、e3 | 45 + 60 = 105 |

对账文件使用日报表头，第三列填写事件数量而不是编号。不要直接把待验收的程序输出当作预期值，否则同一个错误会同时出现在两边。

## 验证成功和失败

在仓库根目录用 JDK 21 和 Bash 执行：

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
work=$(mktemp -d)
batch=io.github.javamastery.exercises.data.BatchManifest
java -cp "$module/solution/target/classes" "$batch" Asia/Shanghai "$work/daily.tsv" \
  "$module/batch.tsv" "$module/control.tsv"
cat "$work/daily.tsv"
```

对账文件先写核心课，日报先写基础课。两者顺序不同，按日期和课程匹配仍能通过。省略最后一个参数时只做上一课的清单校验。

接着仅在临时目录中改动预期值，保持总数 180 不变：

```bash
cp "$work/daily.tsv" "$work/before.tsv"
sed -e 's/105$/106/' -e 's/75$/74/' "$module/control.tsv" > "$work/wrong.tsv"
java -cp "$module/solution/target/classes" "$batch" Asia/Shanghai "$work/daily.tsv" \
  "$module/batch.tsv" "$work/wrong.tsv"
echo $?
cmp "$work/before.tsv" "$work/daily.tsv"
```

进程应返回非零，指出首个不匹配的日期、课程、实际统计值和对账行号。cmp 应成功，因为验证失败时尚未调用发布方法。

## 练习与验收

在 starter 的 BatchManifest.run 中完成清单校验和汇总，若提供对账文件，在发布前调用 Reconciliation.verify。输出不能覆盖对账文件。

1. 按业务日期、课程编号建立待核对表，使用聚合步骤已保证唯一的日报行作为输入。
2. 检查固定表头及每行四列，逐行解析日期并取出对应键。键不存在意味着预期多列了一项或重复出现。事件数和分钟数必须与实际值的标准十进制文本完全一致。
3. 每个键只能匹配一次。读到文件末尾时，待核对表必须为空，否则预期漏列了某项。任何异常都要中止发布。

解除 ReconciliationTest 的禁用后执行：

```bash
mvn -B -pl exercises/extensions/data/starter -Dtest=ReconciliationTest test
```

这次对账确认的是每日课程级别的两项指标。即使全部匹配，仍不能证明每个事件编号和时间都正确。排查明细问题时应保留原始输入和独立的上游记录。
