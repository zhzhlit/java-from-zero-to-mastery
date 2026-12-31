---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 开源协作：最小复现与回归验证

## 学习目标

把一个边界问题缩成可运行的测试，区分观察到的现象和已确认的根因，再写一份别人可以独立验证的 PR 说明。

## 前置知识

掌握整数除法、JUnit 和 Maven 模块运行命令。阅读[贡献指南](https://github.com/zhzhlit/java-from-zero-to-mastery/blob/main/CONTRIBUTING.md)中的本地验证与 PR 检查项。

## 真实问题场景

列表接口只返回总记录数和页大小，页面自行计算总页数。普通数据正确，但当总量为 2147483647、每页 2 条时，旧实现返回 -1073741824，预期是 1073741824。

## 核心概念

最小复现需要输入、期望、实际和运行环境。不需要启动整个服务：调用 PageCounts.pages 就能观察错误。提交真实报告时，再写明受影响的版本或 commit。

## 原理与设计思想

旧公式 (total + size - 1) / size 在除法前就可能超出 int 范围。合法的页数最多等于总量，因此可先求商，再根据余数是否非零决定加一。无需更改方法参数或返回类型。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)启用 starter 的边界测试，从仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/contribution/starter -am test
```

记录失败中的期望值和实际值。只修改 PageCounts.pages 的计算，再执行同一条命令；启用后四项测试应全部通过。

## 常见错误与排查

若只看到构建成功，先检查报告中边界测试是否仍被禁用。若精确整除时多出一页，检查是否无条件给商加一。空列表应返回零，不应被修复改成一页。

## 最佳实践及边界

PR 可以写：“分页分子在除法前溢出；改为按商和余数向上取整，未改变非法输入规则。”列出实际运行的命令和结果，不勾选未运行的检查。演练输出留在本地，不必创建公开 Issue。

## 分级练习

- 基础：写下最小输入、实际和期望，再复现一次。
- 进阶：修复计算，核对零记录、整除和非法输入规则。
- 挑战：写一份包含基线、复现命令和改动范围的 PR 草稿，让同学独立验证。

## 面试与复习题

为什么最后的页数能用 int 表示，原公式仍会出错？只改用 long 中间量与先求商相比，各保留了哪些约束？

## 本章总结

一份可核验的贡献要交代如何复现、定位到哪一步、修改了什么，以及原用例有没有继续通过。

## 下一步

对照[练习说明](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)中的 solution 结果，审查 PR 草稿是否能在没有原作者协助的情况下重跑。
