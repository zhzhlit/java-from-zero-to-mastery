---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-02"
---

# 工具开发：检查练习目录完整性

## 学习目标

在 CI 中识别反应堆已经登记的练习里缺少的一侧模块，以及缺少的主题说明。

## 前置知识

完成[导出练习配对清单](./41-reactor-inventory.md)，了解完整清单为什么只列出成对的模块。

## 原理与设计思想

以反应堆里已经登记的 starter 或 solution 为线索定位主题，验证它的两侧都被登记，并且主题下有仓库内的 `README.md`。仅在磁盘建好了 solution 而未将其加入反应堆，仍应报告缺失。检查范围使用相对目录，不按模糊关键词筛选。

## 可运行代码

在仓库根目录使用 JDK 21 执行同一条 CI 命令：

```bash
java exercises/extensions/jar/solution/src/main/java/io/github/javamastery/exercises/jar/ReactorLookup.java --check-pairs . exercises
```

成功时输出通过检查的配对数量。发现缺失时返回 6，将主题和原因写入 stderr；指定范围没有已登记的练习时返回 3，不当作通过。若使用打包 JAR，在 `--check-pairs` 前加 `--reactor`。

## 动手练习

在 JAR 工具 starter 中实现检查。启用 ReactorLookupTest，验证未登记的相邻目录不会通过、范围外的主题不会影响结果，以及缺失问题可以一次报告。

## 最佳实践及边界

本课原始实现只从默认反应堆发现练习，不能发现两侧都未登记的主题。[下一课](./43-reactor-unlisted-exercises.md)扩展了当前命令的发现范围；README 正文和纯 Node.js 练习仍不在审计范围内。

## 本章总结

查询回答「现在能运行哪些练习」，审计回答「已经登记的练习还缺什么」。把后者放进 CI，能在变更合入前发现目录遗漏。
