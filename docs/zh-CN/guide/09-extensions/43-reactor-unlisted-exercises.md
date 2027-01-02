---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-02"
---

# 工具开发：发现未登记的练习

## 学习目标

在目录审计中区分「磁盘上存在」和「已经加入 Maven 默认反应堆」，发现两侧都漏登记的练习。

## 前置知识

完成[检查练习目录完整性](./42-reactor-pair-audit.md)，理解只读聚合 POM 会漏掉什么。

## 原理与设计思想

审计汇总两类主题：反应堆已有的练习，以及指定范围内带有 `starter/pom.xml` 或 `solution/pom.xml` 的目录。再以反应堆为准判断两侧是否登记。有 POM 但未登记只意味着应当审计，不意味着 Maven 能直接构建该模块。

遍历不跟随遇到的符号链接，跳过 `src`、`target`、`node_modules` 和隐藏目录，也不展开已识别的 starter 或 solution 子树。没有 POM 的纯 Node.js 练习不会因为同名目录而误报。

## 可运行代码

使用 JDK 21，从仓库根目录执行：

```bash
java exercises/extensions/jar/solution/src/main/java/io/github/javamastery/exercises/jar/ReactorLookup.java --check-pairs . exercises
```

Java CI 沿用同一命令。两侧都未登记时返回 6，分别列出 starter 和 solution。普通 `--pair` 和 `--list-pairs` 不变，只展示默认反应堆中的配对。本工具不解析 profile；只供 profile 使用的练习要按项目约定排除在审计范围之外。

## 动手练习

在 JAR 工具 starter 实现目录补查，启用 ReactorLookupTest。给临时仓库增加一对 POM，但不改聚合声明，确认审计能发现它、查找命令却不会把它列为可构建练习。再把同样的目录放到 `target` 下，确认不会误报。

## 本章总结

发现问题需要看目录和构建声明两份证据；决定可构建范围时，仍以声明为准。
