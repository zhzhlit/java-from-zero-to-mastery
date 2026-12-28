# 数据工程综合验收

日报发布失败后，看到文件还在，并不能说明这次计算成功了。它可能是[原子发布](./07-report-publication.md)保留下来的旧版本。要确认恢复，既要看本次进程结果，也要核对发布文件的内容。

## 交付一个可以独立运行的批处理

用 JDK 21 在仓库根目录执行：

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
app="$module/solution/target/learning-events-solution-0.8.15-SNAPSHOT.jar"
output="$module/solution/target/daily.tsv"
java -jar "$app" Asia/Shanghai "$output" "$module/batch.tsv" "$module/control.tsv"
cat "$output"
```

JAR 入口为 BatchManifest。输入文件在包外，清单中的文件名相对清单所在目录解析。交付样例时同时提供 batch.tsv、control.tsv、events.tsv 和 late.tsv。上面的输出文件放在构建目录，下一次 clean 会删除它。

## 核对一次完整运行

1. [导入](./05-event-ingestion.md)：两份文件共七条数据，零分钟和非法日期各拒绝一条。检查日志中的来源文件、行号和原因。
2. [跨文件重算](./08-batch-replay.md)：五条合法记录中 e1 重复一次。日志应有 `duplicates=1 rejected=2`。重复和拒绝是两种不同情况。
3. [按业务日汇总](./06-daily-learning.md)：上海时区的 2026-01-02 有两门课，每门两条事件。基础课 105 分钟，核心课 75 分钟。
4. [清单校验](./09-batch-manifest.md)逐文件检查行数和坏行限制，[对账](./10-report-reconciliation.md)按日期和课程核对两项指标。进程成功后读回文件，检查表头、顺序和全部数据行。

## 两次故障演练

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)中的 BatchPipelineIT 将四份文件复制到临时目录。每次启动一个独立的 Java 进程，只对副本注入故障。

| 场景 | 中间一次运行 | 恢复后的证据 |
| --- | --- | --- |
| 补传文件被截断，只剩一条事件 | 清单预期两条，实际一条，退出非零；旧文件逐字节不变 | 恢复完整输入，进程成功，重算结果与原文件相同 |
| e6 从 15 分钟改成 20 分钟 | 输入行数没变，但核心课变成 80 分钟，对账失败；旧文件仍是 75 分钟 | 模拟上游确认更正后更新独立对账样例，再次执行成功，核心课变为 80 分钟 |

第二组演练能识别一种假成功：进程返回零，却根本没更新目标文件。真实工作中，如果对账不一致，先查明修改依据，不能直接用程序输出覆盖对账表。

## 动手验收

在 starter 完成前六课，再补齐 BatchPipelineIT.assertPublished。调用已有的 launch，检查本轮退出码与诊断计数，并读取临时目录下的日报。不能只比较总分钟数。解除测试类禁用后运行：

```bash
mvn -B -pl exercises/extensions/data/starter -am clean verify
```

检查对应模块 target/failsafe-reports 中 BatchPipelineIT 的报告：应执行两项、跳过零项。仅运行 test 不会启动打包后的程序。

用自己的话记录一次故障：哪一条输入发生变化、哪个检查先报错、旧结果是否完整、重跑后应保持原值还是发布新值。这套验收针对单机、固定输入、单个发布者，不验证并发调度或断电恢复。
