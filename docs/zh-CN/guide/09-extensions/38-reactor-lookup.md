---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 工具开发：查找并运行 Maven 练习模块

## 学习目标

从 Maven 聚合关系查出练习的当前位置和 artifactId，避免为了运行一个练习记住长路径。

## 前置知识

完成[测试、Maven 与工程化验证](../03-engineering-foundation/01-testing-maven-ci.md)，了解 starter 和 solution 的用途。

## 原理与设计思想

从仓库根 POM 出发，只遍历每个项目直属 `modules` 中声明的模块目录。用 XML 解析器读取直属的 `artifactId`，不要把 `parent` 和 `dependencies` 里的同名字段误当成当前项目。结果按模块路径排序，关键词可匹配路径或标识，不区分大小写。

本工具只查询仓库里的默认聚合声明，不构建 Maven 的完整项目模型，也不加载 profile、依赖或外部 XML。没有接入聚合构建的练习，例如仅使用 Node.js 的课程，仍应查阅练习索引。

## 可运行代码

用 JDK 21 在仓库根目录直接运行参考实现，不需要先打包查找工具：

```bash
java exercises/extensions/jar/solution/src/main/java/io/github/javamastery/exercises/jar/ReactorLookup.java . transactions-solution
mvn -B -pl :spring-boot-jdbc-transactions-solution -am verify
```

第一条命令应返回 `spring-boot-jdbc-transactions-solution` 和 `exercises/spring/transactions/solution`。第二条命令用唯一的 artifactId 选中目标，并一起构建需要的项目。若多个模块使用同一个 artifactId，改用查询结果中的模块路径。

## 常见错误与排查

如果只找到 starter，确认关键词是否包含 `solution`；两者都显示时，先选与当前学习步骤匹配的版本。退出码 2 表示参数错误，3 表示没找到，4 表示构建目录或 POM 无法读取，成功返回 0。

## 动手练习

在 [JAR 工具练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/jar)的 starter 实现 ReactorLookup，启用 ReactorLookupTest。验证父 POM 中的标识不会误报、未被聚合的目录不会出现、读取中断不会输出不完整的匹配。

## 面试与复习题

为什么递归搜索所有 `pom.xml` 不等于枚举反应堆模块？什么时候模块路径比 artifactId 更适合作为选择器？

## 本章总结

目录用于组织学习，反应堆决定构建范围。先按主题定位，再按明确的构建坐标运行练习。

## 下一步

[成对查找练习骨架和参考实现](./39-reactor-pairs.md)，遇到重名标识时改用明确的相对路径。
