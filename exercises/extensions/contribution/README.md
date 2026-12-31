# 开源协作练习

[第 133 课：最小复现与回归验证](../../../docs/zh-CN/guide/09-extensions/22-contribution-repro.md)

本练习的 starter 刻意保留分页溢出问题，常规测试仍可运行。启用 PageCountsTest 中的边界测试，先记录失败输出，再修复计算；不要改动预期值或输入契约。

```bash
mvn -B -pl exercises/extensions/contribution/starter -am test
mvn -B -pl exercises/extensions/contribution/solution -am test
```

使用 JDK 21。完成后两组各应通过 4 项测试。只在本地练习写 Issue 和 PR 说明，不提交演练 Issue。
