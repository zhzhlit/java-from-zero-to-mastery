# JAR 清单检查工具

[第 112 课](../../../docs/zh-CN/guide/09-extensions/01-jar-inspector.md)使用 JDK 21 和 Maven，在仓库根目录操作。参考实现只依赖 JDK。

```bash
mvn -B -pl exercises/extensions/jar/solution -am clean verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
java -jar "$tool" "$tool"
```

在 starter 的 `JarInspector.inspect` 中打开 JarFile，读取主清单的 Main-Class 和 Start-Class，遍历一次条目并统计 .class 与 .jar 文件。不要展开嵌套包、加载类或执行输入文件。清单缺失时仍需统计，缺少的属性返回 null。用 try-with-resources 释放文件，读取异常交给 run 处理。

解除 `JarInspectorTest` 的 `@Disabled`，执行：

```bash
mvn -B -pl exercises/extensions/jar/starter -am clean verify
```

验收：合法输入退出码为 0；损坏或缺失的文件为 1；参数错误为 2。错误消息只写入标准错误流。

## 类文件版本检查

[第 113 课](../../../docs/zh-CN/guide/09-extensions/02-jar-release.md)在同一个工具上增加目标版本检查。沿用上面的 tool 变量：

```bash
java -jar "$tool" --release 21 "$tool"
java -jar "$tool" --release 17 "$tool"
```

第二条预期退出码为 3，因为本工具由 Java 21 编译。工具本身仍在 JDK 21 上运行。

完成 starter 的 `ReleaseCheck.check`，只读取目标版本视图中各类文件的前八个字节。解除 `ReleaseCheckTest` 的禁用，验证高版本、预览类、错误文件头和多版本覆盖。检查仅针对外层归档，不保证程序一定能运行。

## Spring Boot 直接依赖

[第 114 课](../../../docs/zh-CN/guide/09-extensions/03-boot-libraries.md)增加可选参数 `--boot-libs`。在仓库根目录构建 Web 后运行：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
app=flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
java -jar "$tool" --release 21 --boot-libs "$app"
```

完成 starter 的 `ReleaseCheck.checkBoot` 和 `copy`，启用 `BootLibrariesTest`。只扫描 BOOT-INF/lib 下直属的 .jar 文件，单个复制上限 64 MiB，累计上限 256 MiB。每次只保留一个随机命名的临时文件，并在失败时同样清理。没有直接依赖或读取出错返回 1，版本不兼容返回 3。

## 打包后验收

[第 115 课](../../../docs/zh-CN/guide/09-extensions/04-jar-cli-review.md)使用 Failsafe 启动实际生成的工具。先完成前面三课，再实现 starter 测试目录下的 `JarInspectorIT.launch` 并解除类上的禁用标记。

```bash
mvn -B -pl exercises/extensions/jar/starter -am clean verify
mvn -B -pl exercises/extensions/jar/solution -am clean verify
```

核对各模块 `target/failsafe-reports` 中的 JarInspectorIT 报告。本课的 3 项可执行 JAR 验收应全部通过，后续课程会增加用例。仅执行 test 不会验证生成的 JAR。

## 查找 Maven 练习模块

[第 160 课](../../../docs/zh-CN/guide/09-extensions/38-reactor-lookup.md)读取当前仓库的 Maven 聚合关系。在 starter 中完成 ReactorLookup 并启用 ReactorLookupTest；solution 可以用 JDK 21 直接运行源文件。

[第 161 课](../../../docs/zh-CN/guide/09-extensions/39-reactor-pairs.md)增加 `--pair`，成对报告同一主题的模块选择器并拒绝模糊结果。

[第 162 课](../../../docs/zh-CN/guide/09-extensions/40-reactor-delivery.md)通过同一个工具 JAR 的 `--reactor` 入口查询工作区之外的仓库。

[第 163 课](../../../docs/zh-CN/guide/09-extensions/41-reactor-inventory.md)用 `--reactor --list-pairs` 导出完整或按关键词筛选的配对清单。

[第 164 课](../../../docs/zh-CN/guide/09-extensions/42-reactor-pair-audit.md)增加 `--check-pairs`，检查指定目录下已登记的练习是否缺少配对模块或 README，并接入 Java CI。

[第 165 课](../../../docs/zh-CN/guide/09-extensions/43-reactor-unlisted-exercises.md)扩展审计范围到磁盘上已有 POM、但两侧都未登记的练习。
