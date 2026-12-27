# 检查 Spring Boot 内嵌依赖

[上一课](./02-jar-release.md)检查了外层归档。如果应用类用 Java 17 编译，而依赖中某个类要求 Java 21，单看应用类就可能漏报。本课给同一个工具增加可选参数 `--boot-libs`，不改变默认模式。

## 对照两次检查

在仓库根目录使用 JDK 21：

```bash
mvn -B -pl exercises/extensions/jar/solution,flagship-project/course-manager-web/solution -am clean verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
app=flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
java -jar "$tool" --release 21 "$app"
java -jar "$tool" --release 21 --boot-libs "$app"
```

在本课版本的 Web 包上，第一条检查 136 个类，第二条检查 19,903 个类，两次均未发现版本不兼容。可用 `jar tf "$app"` 查看 BOOT-INF/lib 下的依赖。数量随构建产物和目标版本变化，不要把它们写成固定断言。

改用目标 17，查看退出码：

```bash
java -jar "$tool" --release 17 --boot-libs "$app"
echo $?
```

本课实测有 3,329 个类不兼容，退出码为 3。工具先检查外层，再按归档顺序检查直接依赖。First mismatch 只报告第一个不匹配项，不代表其他条目都能通过。

## 用一个反例定位问题

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/jar)的 BootLibrariesTest 构造了只有一个应用类和一个直接依赖的场景。App.class 的主版本为 61，依赖中的 Lib.class 为 65。目标 17 下，普通检查通过，带依赖的检查输出：

```text
Checked: 2
Incompatible: 1
First mismatch: BOOT-INF/lib/example.jar!/Lib.class (65.0)
```

感叹号前是依赖在应用包中的路径，后面是依赖内部的实际类文件路径。每个依赖按自己的清单选择多版本类，不能沿用外层清单。

## 实现与边界

1. 先调用 ReleaseCheck.check，保留外层计数和第一个不匹配项。仅选择 BOOT-INF/lib 下直接以 .jar 结尾的文件，不检查其他目录、子目录或依赖中的依赖。
2. JarFile 需要可随机访问的文件。用 Files.createTempFile 创建临时文件，不把归档中的路径当成本地路径。按实际读取的字节数限制复制：单个依赖不超过 64 MiB，全部依赖合计不超过 256 MiB。写入之前检查是否超出剩余额度。
3. 关闭输出流后用同一个目标版本检查临时文件，累计结果，最后在 finally 中删除临时文件。即使某个依赖损坏，也必须清理并报告依赖路径。
4. 若没有直接依赖、读取失败或超出预算，返回 1，不把未检查的内容当作通过。这里的限制针对复制量，不是整个归档的资源隔离。只对自己构建的包运行。

补齐 starter 的 checkBoot 和 copy，移除 BootLibrariesTest 的禁用标记，再验证：

```bash
mvn -B -pl exercises/extensions/jar/starter -Dtest=BootLibrariesTest test
```

测试用很小的字节流覆盖预算边界，不必构造数百 MiB 的文件。通过仅说明检查范围内的类文件头符合版本要求，仍不能替代应用启动与业务验证。
