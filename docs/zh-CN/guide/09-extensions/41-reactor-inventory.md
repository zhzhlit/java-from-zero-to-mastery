---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-02"
---

# 工具开发：导出练习配对清单

## 学习目标

从同一份 Maven 聚合关系生成可浏览、可筛选的练习清单，区分批量浏览和唯一定位。

## 前置知识

完成[配对查找](./39-reactor-pairs.md)和[交付可执行工具](./40-reactor-delivery.md)。

## 原理与设计思想

`--list-pairs` 沿用 `--pair` 的配对和选择器规则，但允许多个主题命中。每个主题输出一行，按主题路径排序；首行为表头，三列依次为主题、starter 选择器和 solution 选择器，使用制表符分隔。

省略关键词时列出全部完整配对；显式给空白关键词是参数错误。没有匹配时返回 3，只输出诊断，不生成空表。单独运行 `--pair` 仍要求结果唯一。

## 可运行代码

使用 JDK 21，从仓库根目录执行：

```bash
mvn -B -pl :jar-inspector-solution -am verify
tool=exercises/extensions/jar/solution/target/jar-inspector-solution-0.8.15-SNAPSHOT.jar
java -jar "$tool" --reactor --list-pairs . exercises/spring
```

预期返回多条 Spring 练习，例如 `exercises/spring/transactions`。只想验证其中一个练习时，使用对应行的选择器作为 `mvn -pl` 的参数。仅使用 Node.js 或未纳入 Maven 默认聚合的练习仍以练习索引为准。

## 动手练习

在 JAR 工具 starter 中实现清单模式，启用 ReactorLookupTest 和 JarInspectorIT。比较同一宽泛关键词在两种模式下的行为：清单列出多个主题，单对查询明确报告歧义。

## 本章总结

浏览允许多结果，执行前的定位要求唯一。两个命令可共享数据，但不必共享相同的成功条件。

## 下一步

清单会省略不完整的配对，维护者可再[检查练习目录完整性](./42-reactor-pair-audit.md)，找出被省略的主题。
