# 检查类文件版本与多版本 JAR

[上一课](./01-jar-inspector.md)能读出入口类，但编译时用的是 Java 21，部署环境只有 Java 17。能否在发布之前发现版本不匹配？这次给同一工具增加 `--release` 参数。它只读已有文件，不会重新编译。

## 用同一个文件做对照

在仓库根目录使用 JDK 21：

```bash
mvn -B -pl exercises/extensions/jar/solution -am clean verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
java -jar "$tool" --release 21 "$tool"
echo $?
java -jar "$tool" --release 17 "$tool"
echo $?
```

两次运行工具的 JVM 都是 Java 21，变化的是目标版本。第一次检查四个类，退出码为 0。第二次四个类都超出目标版本，退出码为 3，First mismatch 指出第一个不符合要求的条目及版本。参数错误仍返回 2，读取失败返回 1。

## 只读类文件头

按照 [JVM 规范 4.1](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.1)，用 DataInputStream 按顺序读取：

| 字节偏移 | 字段 | 检查 |
| --- | --- | --- |
| 0 至 3 | magic | readInt 读取，应为 `0xCAFEBABE` |
| 4 至 5 | minor | readUnsignedShort 读取，避免把 65535 当成负数 |
| 6 至 7 | major | readUnsignedShort 读取，与目标版本上限比较 |

Java 17 和 21 对应的主版本上限分别是 61 和 65。实现用 `ClassFileFormatVersion.valueOf(target).major()` 取得上限。工具接受 Java 8 至 21 作为目标，不启用预览特性。主版本从 56 起，次版本 65535 表示预览类，计入不兼容；其他非零次版本按错误文件头处理。截断和魔数错误同样属于读取失败。

## 为什么不直接遍历所有条目

假设清单声明了 `Multi-Release: true`，同一个逻辑类有三份实现。练习刻意把 Java 21 编译的内容放进 17 目录，模拟打包错误：

| 目标版本 | 选中的物理条目 | 主版本 | 结果 |
| --- | --- | --- | --- |
| 8 | App.class | 52 | 通过 |
| 17 | META-INF/versions/17/App.class | 65 | 不兼容 |
| 21 | META-INF/versions/21/App.class | 65 | 通过 |

构造 [JarFile](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/jar/JarFile.html) 时显式传入目标版本，再用 versionedStream 遍历生效的逻辑条目。用 getRealName 报告实际选中的路径。不声明多版本时，流中仍可能有版本目录下的文件，应跳过这些未启用的条目。原来的清单检查继续统计物理文件数。

## 动手验证

完成[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/jar)的 ReleaseCheck.check。解除 ReleaseCheckTest 的禁用标记，运行：

```bash
mvn -B -pl exercises/extensions/jar/starter -Dtest=ReleaseCheckTest test
```

测试只构造八字节的类文件头，并不包含完整字节码。尝试移除多版本声明，解释为什么目标 17 不再报错。再用上一课的 Spring Boot 可执行包试一次：外层类会被检查，嵌套依赖不会递归展开。即使退出码为 0，也要检查 Checked 是否为零；工具没有验证 API 是否存在、类能否链接或业务能否运行。
