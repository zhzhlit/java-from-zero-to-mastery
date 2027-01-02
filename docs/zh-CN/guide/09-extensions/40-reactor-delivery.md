---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 工具开发：交付可执行的模块查询工具

## 学习目标

让现有工具 JAR 同时支持归档检查和 Maven 模块查询，避免为了运行查询命令依赖工具源码。

## 前置知识

完成[配对查找 starter 与 solution](./39-reactor-pairs.md)和[命令行工具交付验收](./04-jar-cli-review.md)。

## 原理与设计思想

只在第一个参数是 `--reactor` 时分发到 ReactorLookup。入口剥掉这个参数，将后续参数和输出流交给原实现，不重新解析 POM，也不重新定义退出码。归档检查和版本检查仍使用原命令。

## 可运行代码

使用 JDK 21，在仓库根目录执行：

```bash
mvn -B -pl :jar-inspector-solution -am verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
java -jar "$tool" --reactor --pair . transactions
java -jar "$tool" "$tool"
```

第一条 Java 命令返回事务练习的 starter 和 solution，第二条仍检查 JAR 主类和条目。也可以从其他目录调用，分别传入工具 JAR 和目标仓库的路径。

## 动手练习

在 starter 完成入口分发，启用 JarInspectorIT。测试从独立临时目录运行打包 JAR，目标仓库名称含空格：核对配对结果、无匹配返回 3、缺少参数返回 2，以及旧 JAR 检查命令仍通过。

## 常见错误与排查

`--pair` 是查询模式的选项，应放在 `--reactor` 后。若归档文件本身恰好名为 `--reactor`，传入带目录的路径（如 `./--reactor`）即可继续检查该文件。

## 本章总结

用一个交付物承载两个清晰的入口，复用原实现，并用打包后的真实命令证明新旧契约都成立。

## 下一步

需要浏览整个阶段时，[导出练习配对清单](./41-reactor-inventory.md)，不用逐个查询主题。
