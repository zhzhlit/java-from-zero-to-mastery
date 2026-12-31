---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 工具开发：配对查找 starter 与 solution

## 学习目标

快速定位同一主题的练习骨架和参考实现，并生成不会被重名标识误导的 Maven 选择器。

## 前置知识

完成[查找并运行 Maven 练习模块](./38-reactor-lookup.md)。

## 真实问题场景

知道一个 solution 的名字，想先运行对应的 starter。只靠字符串替换可能定位到未纳入反应堆的目录，也可能误选另一个同名模块。

## 原理与设计思想

先读取当前 Maven 聚合关系，再按相邻目录配对：两个模块必须分别名为 `starter` 和 `solution`，并且都出现在反应堆里。关键词可以匹配主题聚合模块或任一侧，但只输出完整的一对。完整反应堆内的 artifactId 唯一时才用 `:artifactId`，否则用模块相对路径。

## 可运行代码

使用 JDK 21，从仓库根目录执行：

```bash
java exercises/extensions/jar/solution/src/main/java/io/github/javamastery/exercises/jar/ReactorLookup.java --pair . transactions
mvn -B -pl :spring-boot-jdbc-transactions-starter -am compile
mvn -B -pl :spring-boot-jdbc-transactions-solution -am verify
```

工具的三列依次是角色、Maven `-pl` 选择器、模块目录。命令只定位模块，不自动运行 Maven。若路径包含空格，传给 `-pl` 时应将整个选择器加引号。

## 常见错误与排查

找不到完整配对返回 3；找到多个配对返回 5，候选主题写入 stderr，stdout 不给出任何可误用的选择器。此时用上一层路径或更精确的模块名重试。

## 动手练习

在 JAR 工具 starter 中实现 `--pair` 并启用 ReactorLookupTest。构造一个未声明 solution 的目录、两个同名标识，以及两个都匹配关键词的主题，分别核对行为。

## 本章总结

练习配对由当前构建与目录关系决定。定位不唯一时明确让调用方选择，不用猜测替代构建边界。

## 下一步

将查找入口[随可执行 JAR 交付](./40-reactor-delivery.md)，用打包产物从其他目录查询。
