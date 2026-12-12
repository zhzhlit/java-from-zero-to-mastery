# Maven 依赖审计与升级验证练习

使用 Java 21、Maven 与 Node 22。练习比较两份 Maven 解析结果，不增加项目依赖，也不需要 Docker。

## 练习

在 `starter/compare-trees.mjs` 实现 `compareTrees(baseline, candidate)`：

1. 校验两份 JSON 树来自同一个 Maven 模块，只统计根节点下的依赖。
2. 用 `groupId:artifactId:type[:classifier]` 区分依赖。同一坐标的版本必须一致；跟踪它出现的 scope、是否 optional、是否直接依赖以及父路径。
3. 输出 `{ project, changes }`，差异按坐标排序。每项包含 `coordinate`、`before`、`after`；版本和出现路径都不变的不输出，新增或删除用 `null` 表示缺失的一侧。调整树中节点顺序不应改变结果。
4. 无效快照必须报错；不要把解析失败当成“没有变化”。

去掉 starter 测试中的 `test.skip` 后运行：

```bash
node --test exercises/ci/deps/starter/*.test.mjs
```

参考实现和命令行：

```bash
node --test exercises/ci/deps/solution/*.test.mjs
node exercises/ci/deps/solution/compare-trees.mjs baseline.json candidate.json
```

报告有差异仍退出 0，表示成功生成报告；参数、文件或输入错误则非零退出。报告不判断某个版本是升级、降级或更安全。

## 实际依赖树

按[中文课程](../../../docs/zh-CN/guide/08-microservices-cloud-native/17-dependency-audit.md)为 JDBC solution 导出 H2 版本调整前后的依赖树，检查差异，并分别运行回归测试。导出时使用同一个模块、相同 profile 和筛选条件，不启用显示被 Maven 仲裁丢弃节点的 verbose 模式。
