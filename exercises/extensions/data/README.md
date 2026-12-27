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
