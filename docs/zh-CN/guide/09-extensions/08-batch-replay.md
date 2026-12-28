# 迟到事件与多文件重算

昨天的[学习日报](./07-report-publication.md)已经发布，今天又收到一个文件。里面既有补传的学习记录，也有昨天已经收到的事件。直接追加会重复计时，只用新文件覆盖又会丢掉旧数据。

## 用完整输入重算

在仓库根目录使用 JDK 21 和 Bash。原始 events.tsv 和补传的 late.tsv 各有自己的表头。

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
output="$module/solution/target/daily.tsv"
replay=io.github.javamastery.exercises.data.BatchReplay
java -cp "$module/solution/target/classes" "$replay" Asia/Shanghai "$output" \
  "$module/events.tsv" "$module/late.tsv"
cat "$output"
```

| 日期 | 课程 | 唯一事件 | 分钟 |
| --- | --- | ---: | ---: |
| 2026-01-02 | JAVA-BASICS | 2 | 105 |
| 2026-01-02 | JAVA-CORE | 2 | 75 |

补传的 e1 使用 UTC 表示同一瞬间，归一化后与旧记录相等，因此基础课仍是 105 分钟。e6 虽然晚到，发生时间却早于 e5，仍按事件时间计入对应日期。七条输入中四条唯一、一条重复、两条格式错误。诊断中的行号从每个文件的表头重新计算。

## 验证顺序与失败

```bash
cp "$output" "$output.before"
java -cp "$module/solution/target/classes" "$replay" Asia/Shanghai "$output" \
  "$module/late.tsv" "$module/events.tsv"
cmp "$output.before" "$output"
```

颠倒输入顺序后报表应逐字节相同。再把最后一个输入改成不存在的文件，进程应返回非零，cmp 仍应成功。若相同编号的内容冲突，不论文件顺序如何都要拒绝整批，不用“后读到的覆盖先读到的”作为纠错规则。

## 实现练习

在[数据工程练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)的 starter 中完成前面三课，再实现 BatchReplay.run：

1. 把 DailyLearning.summarize 中的首次事件表、分组表和计数提取为批次状态。单文件模式也走同一套逻辑。不能先把每份日报相加，因为汇总后已丢失事件编号。
2. 按顺序打开文件，用 EventImport.read 分别校验表头并消费记录，关闭一个文件再读下一个。错误信息带上来源路径。目标已存在时用 Files.isSameFile 检查它是否指向输入文件。
3. 所有文件读完后才调用 DailyLearning.publish。不要在循环中更新正式文件。解除 BatchReplayTest 的禁用并执行：

```bash
mvn -B -pl exercises/extensions/data/starter -Dtest=BatchReplayTest test
```

每次运行都会重新建立内存中的去重表。它不保存跨进程的历史，也不能检测命令行漏传了某份文件。完整输入集和运行期间文件不变是这次重算的前提。
