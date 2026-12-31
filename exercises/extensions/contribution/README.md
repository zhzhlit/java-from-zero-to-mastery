# 开源协作练习

[第 133 课：最小复现与回归验证](../../../docs/zh-CN/guide/09-extensions/22-contribution-repro.md)

本练习的 starter 刻意保留分页溢出问题，常规测试仍可运行。启用 PageCountsTest 中的边界测试，先记录失败输出，再修复计算；不要改动预期值或输入契约。

```bash
mvn -B -pl exercises/extensions/contribution/starter -am test
mvn -B -pl exercises/extensions/contribution/solution -am test
```

使用 JDK 21。完成后两组各应通过 4 项测试。只在本地练习写 Issue 和 PR 说明，不提交演练 Issue。

## 兼容性检查

[第 134 课](../../../docs/zh-CN/guide/09-extensions/23-contribution-compatibility.md)在保留 int 入口的前提下增加 long 重载。先完成上一课，再实现重载、复用计算并启用 PageCountsCompatibilityTest；两课合计 7 项测试。

## 旧客户端自动验收

[第 135 课](../../../docs/zh-CN/guide/09-extensions/24-contribution-binary-check.md)用 LegacyClientTest 固定旧签名，编译客户端后只使用新版库运行。实现 starter 的编译和加载步骤，解除该测试禁用；三课合计 8 项测试。

## 发布产物验收

[第 136 课](../../../docs/zh-CN/guide/09-extensions/25-contribution-jar-check.md)完成 PackagedCompatibilityIT 并解除禁用。从仓库根目录运行 `mvn -B -pl exercises/extensions/contribution -am clean verify`，检查每个模块的 8 项单元测试和 1 项 JAR 集成测试。

## 发布综合验收

[第 137 课](../../../docs/zh-CN/guide/09-extensions/26-contribution-review.md)用空 JAR 和仅包含 long 重载的 JAR 验证发布检查会拒绝不兼容产物。完成 PackagedCompatibilityIT 的负例并解除禁用。运行上面的 clean verify，最终每个模块应通过 8 项单元测试和 3 项集成测试。
