# Java 模块化与依赖边界练习

使用 Java 21 的 JPMS，分离课程 API 与实现。无第三方运行时依赖，不启用 preview，不修改其他模块的编译方式。

## 结构与任务

| Maven 子模块 | JPMS 模块名 | 职责 |
| --- | --- | --- |
| contract | io.github.javamastery.exercises.modularity.api | 导出 Course 与 CourseCatalog |
| starter | io.github.javamastery.exercises.modularity | 可编译骨架，8 项测试类级禁用 |
| solution | io.github.javamastery.exercises.modularity | 完整实现，8 项测试启用 |

starter 与 solution 是替代实现，使用同一 JPMS 名称；它们可以在 Maven reactor 中分别构建，但运行时的同一 module path 只能选择一个，不要把两者一起放进去。

starter 任务：

1. 补全 ListCourseCatalog 的构造、all 与 find。
2. 将 module-info 中的 API 依赖改为 requires transitive，导出公共工厂所在包，不导出 internal。
3. 移除 ModularityBasicsTest 上的 `@Disabled`，验证可读性与封装。

Course 校验正数 ID、非空白且长度不超过 200 的标题；目录复制输入，不接受 null 列表、null 元素或重复 ID。all 返回保留输入顺序的不可修改列表；find 要求正数 ID，不存在时返回 Optional.empty。空目录合法，目录没有修改、持久化或跨进程同步操作。

## 构建与运行

```bash
mvn -B -pl exercises/modularity-basics/starter -am test
mvn -B -pl exercises/modularity-basics/solution -am verify
java --module-path exercises/modularity-basics/contract/target/classes:exercises/modularity-basics/solution/target/classes --module io.github.javamastery.exercises.modularity/io.github.javamastery.exercises.modularity.ModularityDemo
```

```text
Named module: true
Courses: 2
Course 1: Java 模块化
```

命令在仓库根目录执行；Windows 的路径列表分隔符改为 `;` 并用引号包住整个路径列表。上例使用编译后的目录，也可将两个目录分别替换为对应 target 下构建出的 JAR。JPMS 模块名来自 module-info，不是 Maven artifactId 或 JAR 文件名。

## 边界如何验证

普通 JUnit 行为测试在 classpath 上编译、运行，配置仅限本练习的测试阶段；主代码仍编译为命名模块。不能把这些普通测试冒充 JPMS 隔离验证。

额外的三个 JavaCompiler 消费者用例使用真实 module path、空 classpath 和独立的 module-info：只 requires 实现模块时可以使用工厂及传递可读的 API；导入未导出的 public internal 类会编译失败；仅 requires API 时不能访问实现工厂。另一个用例检查构建产物的 exports、requires transitive 与非 open 描述符。预期编译失败是断言内容，不是跳过验证或忽略构建错误。

其余四项测试覆盖 Course 校验、空目录/查询、输入复制/顺序/不可修改、重复 ID 与 null。需要完整 JDK 21；缺少 JavaCompiler 时测试失败，不静默跳过。不添加 --add-exports、--add-opens 或 ALL-UNNAMED 绕过边界。

## 设计范围

公共 Catalogs 工厂返回 API 的 CourseCatalog，不在签名中暴露具体实现。实现类虽然为跨包调用而声明 public，internal 包未 exports，因此模块外的普通消费者不能直接引用。

requires transitive 用于本例公共签名暴露的 API 可读性，不等于复制依赖或自动导出依赖的所有包。exports 也不等于为深层反射 opens；本例不开放反射访问。

边界依赖正确的 module path 启动方式。若改用 classpath，模块描述符不会提供相同的隔离，演示会报告 Named module: false。JPMS 不是抵御恶意本地代码的安全沙箱，也不处理业务授权。

本章没有把全仓库迁移到 JPMS，不引入自动模块、split package、反射框架兼容、ServiceLoader 或 jlink 打包。保留这些边界，避免把基础练习扩成应用迁移项目。

- [JLS 7.7 模块声明](https://docs.oracle.com/javase/specs/jls/se21/html/jls-7.html#jls-7.7)
- [javac 模块路径](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html)
