---
title: Java 模块化与依赖边界
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-27"
---

# Java 模块化与依赖边界

## 目标与入口

- 区分 Maven 构建单元、Java 包和 JPMS 命名模块。
- 用 requires、requires transitive 与 exports 表达依赖和公开边界。
- 编译独立消费者，验证公开入口可用而内部实现不可直接访问。

先完成[虚拟线程与资源限流](./06-virtual-thread-limits.md)，并复习[接口](../02-java-core/04-interfaces.md)。本章新增 modularity-basics，使用独立 contract/starter/solution，不迁移已有框架练习。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/modularity-basics/starter)：补全目录及模块声明，再启用 8 项测试。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/modularity-basics/solution)：完整实现、模块描述符与消费者编译验证。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/modularity-basics#readme)：结构、输入与运行命令。

```bash
mvn -B -pl exercises/modularity-basics/starter -am test
mvn -B -pl exercises/modularity-basics/solution -am verify
```

## 构建依赖不等于模块可读性

Maven POM 决定构建和依赖解析；module-info 决定命名模块的依赖与包可访问边界。一个 Maven 子模块可以产出一个 JPMS 模块，但不能因为 POM 声明了依赖，就省略 module-info 的 requires。

contract 导出 Course 和 CourseCatalog。实现模块提供公共工厂 Catalogs，内部 ListCourseCatalog 不属于公开 API。模块名称来自 module-info，不从文件夹名或 artifactId 自动推导。

```java
module io.github.javamastery.exercises.modularity.api {
    exports io.github.javamastery.exercises.modularity.api;
}
```

```java
module io.github.javamastery.exercises.modularity {
    requires transitive io.github.javamastery.exercises.modularity.api;
    exports io.github.javamastery.exercises.modularity;
}
```

公共工厂的参数和返回类型使用 API 中的 Course、CourseCatalog，因此本例采用 requires transitive，让读取实现模块的消费者也可读取 API。不是所有依赖都需要 transitive，内部实现依赖通常不应无条件传递。

## public 不等于模块外可访问

internal.ListCourseCatalog 为供同模块的不同包调用而声明 public，但 internal 没有 exports。普通模块消费者仍不能 import 它。exports 不会递归导出所有子包，也不同于为深层反射开放包的 opens；本例没有 opens。

这使消费者依赖公共接口而非具体目录实现。目录内部可以改动而不要求消费者直接调用内部类，但接口兼容性仍需维护，JPMS 不会自动替你保证版本兼容或业务权限。

声明规则以 [JLS 7.7](https://docs.oracle.com/javase/specs/jls/se21/html/jls-7.html#jls-7.7) 为准。本章讨论正常模块访问，不将其描述为对恶意本地代码的安全沙箱。

## 用真正的模块路径运行

先完成上面的构建，在仓库根目录执行：

```bash
java --module-path exercises/modularity-basics/contract/target/classes:exercises/modularity-basics/solution/target/classes --module io.github.javamastery.exercises.modularity/io.github.javamastery.exercises.modularity.ModularityDemo
```

演示应显示 Named module: true、课程数 2 与课程标题。Windows 将路径列表分隔符替换为 `;`，并给整个路径列表加引号。

starter 与 solution 故意使用同一个 JPMS 模块名，只能二选一。不要把整个 exercises 目录或两个替代实现同时塞入 module path；若改用 `java -cp`，模块描述符不再提供相同的访问边界，不能拿 classpath 运行成功作为模块化完成证据。

构建得到的两个 JAR 也能分别放入 module path；[javac 文档](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html)说明了目录与 JAR 的模块路径搜索规则。

## 测试覆盖什么

四项行为测试验证值校验、目录查询、不可变列表和重复/null 输入。一项测试读取构建后的描述符。另三项用 JDK JavaCompiler 编译独立命名消费者：

1. 只 requires 实现模块，公开工厂与 API 类型均可使用。
2. 同样读取实现模块，导入 public internal 类仍失败。
3. 只 requires API，不能调用实现模块的工厂。

JUnit 自身的行为测试使用 classpath；真正的边界用例另建 module-info、配置 module path 并清空 classpath。这里明确区分两类证据，不通过 --add-exports 或 --add-opens 让错误用例“通过”。缺少完整 JDK 时直接失败，不跳过编译验证。

starter 的三个目录方法先提供可编译异常骨架；描述符暂时只有普通 requires，没有 exports。完成后改为上面的公开契约，再移除测试类的 `@Disabled`。不要为了通过负向测试删除 public 内部类或把它改成缺失类型。

## 复习与下一步

1. POM 已声明依赖，为什么 module-info 仍需要 requires？
2. 什么情况下公共 API 值得使用 requires transitive？
3. public 类为什么仍可能不能从其他模块 import？
4. exports 与 opens 有什么不同？
5. 为什么 classpath 行为测试不足以证明模块边界？

本章不涉及全仓库 JPMS 迁移、自动模块、反射框架改造或运行时镜像打包。下一步进入 [JFR 事件与性能观察](./08-jfr-task-observation.md)，继续按[学习路线](../../roadmap/index.md)推进。
