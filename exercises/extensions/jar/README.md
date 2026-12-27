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
