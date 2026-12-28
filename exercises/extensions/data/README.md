# 学习事件数据工程

[第 116 课](../../../docs/zh-CN/guide/09-extensions/05-event-ingestion.md)使用 Java 21 逐行导入合成的 [events.tsv](events.tsv)。不需要数据库或正在运行的课程服务。

在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/data/solution -am clean verify
java -cp exercises/extensions/data/solution/target/classes io.github.javamastery.exercises.data.EventImport < exercises/extensions/data/events.tsv
```

标准输出是表头与三条有效记录；标准错误包含第 3 行 MINUTES、第 5 行 TIMESTAMP 和汇总 accepted=3 rejected=2。

在 starter 的 EventImport.readRows 中逐行校验并分发，返回计数。表头由调用者检查，第一条数据的行号是 2。不能把流读取错误或下游异常当作坏行。解除 EventImportTest 的禁用后执行：

```bash
mvn -B -pl exercises/extensions/data/starter -am clean verify
```

## 学习日报

[第 117 课](../../../docs/zh-CN/guide/09-extensions/06-daily-learning.md)沿用上面的构建结果和样例，按指定业务时区统计：

```bash
java -cp exercises/extensions/data/solution/target/classes io.github.javamastery.exercises.data.DailyLearning Asia/Shanghai < exercises/extensions/data/events.tsv
```

完成 starter 的 DailyLearning.summarize，解除 DailyLearningTest 禁用。先按事件编号去重，再按日期和课程排序。相同编号、不同内容必须报错，不得静默覆盖。

## 日报文件发布

[第 118 课](../../../docs/zh-CN/guide/09-extensions/07-report-publication.md)在时区后增加可选的目标文件参数。沿用前面的构建结果：

```bash
module=exercises/extensions/data
java -cp "$module/solution/target/classes" io.github.javamastery.exercises.data.DailyLearning Asia/Shanghai "$module/solution/target/daily.tsv" < "$module/events.tsv"
```

在 starter 实现 DailyLearning.publish，解除 ReportPublicationTest 的禁用。要求非空日报写入同目录临时文件，关闭成功后原子替换，失败时清理临时文件并保留原异常。目标目录需已存在，输入和输出使用不同文件。

## 多文件重算

[第 119 课](../../../docs/zh-CN/guide/09-extensions/08-batch-replay.md)把 [late.tsv](late.tsv) 的迟到事件并入原批次。每次都提供完整输入集，不能只传增量：

```bash
module=exercises/extensions/data
java -cp "$module/solution/target/classes" io.github.javamastery.exercises.data.BatchReplay Asia/Shanghai "$module/solution/target/daily.tsv" "$module/events.tsv" "$module/late.tsv"
```

starter 将 DailyLearning.summarize 的去重和分组状态提取到批次对象，再实现 BatchReplay.run，启用 BatchReplayTest。要求每份输入独立校验表头，跨文件去重，全部读取成功后发布一次。

## 批次清单

[第 120 课](../../../docs/zh-CN/guide/09-extensions/09-batch-manifest.md)使用 [batch.tsv](batch.tsv) 指定文件、数据行数和每份文件允许的坏行上限。在仓库根目录运行：

```bash
module=exercises/extensions/data
java -cp "$module/solution/target/classes" io.github.javamastery.exercises.data.BatchManifest Asia/Shanghai "$module/solution/target/daily.tsv" "$module/batch.tsv"
```

在 starter 中实现 BatchManifest.run，复用上一课批次状态，保留 EventImport.read 返回的单文件计数。全部规则通过后才发布。解除 BatchManifestTest 禁用，运行模块验证。

## 发布前对账

[第 121 课](../../../docs/zh-CN/guide/09-extensions/10-report-reconciliation.md)给 BatchManifest 增加可选的第四个参数 [control.tsv](control.tsv)。示例按上海日期独立列出两门课的预期事件数和分钟数。

```bash
module=exercises/extensions/data
java -cp "$module/solution/target/classes" io.github.javamastery.exercises.data.BatchManifest Asia/Shanghai "$module/solution/target/daily.tsv" "$module/batch.tsv" "$module/control.tsv"
```

starter 在四参数 run 中完成上一课的清单检查，提供对账文件时在 publish 前调用 Reconciliation.verify。实现逐项匹配，解除 ReconciliationTest 禁用。

## 综合验收

[第 122 课](../../../docs/zh-CN/guide/09-extensions/11-data-review.md)将 BatchManifest 打包为可执行 JAR，验证文件截断、对账失败和恢复重跑。

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
java -jar "$module/solution/target/learning-events-solution-0.8.15-SNAPSHOT.jar" Asia/Shanghai "$module/solution/target/daily.tsv" "$module/batch.tsv" "$module/control.tsv"
```

完成前面各课后，在 starter 的 BatchPipelineIT.assertPublished 中启动子进程，核对退出码、重复与拒绝计数、完整日报行。解除禁用并执行 starter 的 clean verify，在 target/failsafe-reports 核对两项集成测试结果。
