# 命令行工具：检查 JAR 清单

同一份 Spring Boot 源码打出了两个 JAR。要判断哪个声明了启动入口，不必把两个应用都启动一遍。用 JDK 21 写一个小工具，读取归档的清单和条目，把结果交给终端或构建脚本。

## 先让工具检查自己

在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/jar/solution -am clean verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
java -jar "$tool" "$tool"
```

第一个路径是 Java 启动器要运行的工具，第二个才是传入 main 的参数。工具的 Maven 配置把入口写入 `META-INF/MANIFEST.MF`。预期看到：

```text
Main-Class: io.github.javamastery.exercises.jar.JarInspector
Start-Class: -
Class entries: 4
Nested JARs: 0
```

用 `jar tf "$tool"` 核对条目。第 112 课初版只有 JarInspector 和嵌套记录 Report 两个类文件。加入[类文件版本检查](./02-jar-release.md)后，ReleaseCheck 和它的嵌套记录 Result 各增加一个。

## 对照普通包和可执行包

复用[课程管理实战](../../projects/course-manager-web.md)的产物：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
base=flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT
java -jar "$tool" "$base.jar"
java -jar "$tool" "$base-exec.jar"
```

普通包没有声明入口，两个属性显示为短横线。重打包后，Main-Class 指向 Spring Boot 启动器，Start-Class 指向业务应用，依赖以嵌套 JAR 的形式出现。Start-Class 是这里的框架约定，不是所有 Java 程序都必须提供的属性。

## 实现三个边界

1. **读取**：用 try-with-resources 打开 JarFile。getManifest 可能返回 null；有清单时只读取主属性，不把某个条目的专属属性当成应用入口。
2. **统计**：遍历 entries，略过目录，按大小写敏感的后缀统计 .class 和 .jar。多版本 JAR 中不同版本的同名类分别计数，嵌套依赖中的类不展开。这里数的是物理条目，不是运行时能加载的类。
3. **退出**：inspect 返回报告，run 把正常输出和错误分别写入两个 PrintStream 并返回整数。只有 main 调用 System.exit。这样 JUnit 能直接验证错误分支，不会终止整个测试进程。

## 验证失败路径

在 Bash 中逐条执行，紧跟命令查看退出码：

```bash
java -jar "$tool" README.md
echo $?
java -jar "$tool"
echo $?
```

第一次输入不是归档，退出码为 1。第二次缺少参数，退出码为 2。合法归档即使没有清单也返回 0。脚本若要判断可执行性，不能仅凭读取成功就发布。

## 动手练习

完成[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/jar)的 starter，解除 JarInspectorTest 上的禁用标记并运行：

```bash
mvn -B -pl exercises/extensions/jar/starter -am clean verify
```

练习在临时目录创建含空 class 条目的归档。它可以被统计，却无法当作真实应用启动。工具不解压、不执行输入包，也不校验其安全性；本课仅使用自己的构建产物。
