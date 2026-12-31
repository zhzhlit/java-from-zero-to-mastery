---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 开源协作：发布验收与失败证据

## 学习目标

用故意不合格的测试产物验证发布检查确实有效，并根据失败原因写明验收范围。

## 前置知识

完成[第 136 课](./25-contribution-jar-check.md)，理解旧客户端、隔离类加载器和 Failsafe 报告。

## 真实问题场景

评审看到“旧客户端成功运行”，还需要知道检查会不会错误放行不兼容的包。若测试从构建目录意外加载了正确版本，即便 JAR 内容错误也可能显示成功。

## 核心概念

正例回答“合格产物能否运行”；负例回答“待捕获的故障出现时，检查能否报告预期错误”。只断言发生任意异常不足以区分缺类、缺方法和测试编译失败。

## 原理与设计思想

所有用例复用同一个旧签名编译步骤和隔离加载入口。交给加载器的 JAR 是唯一变化：

| 产物 | 预期结果 |
| --- | --- |
| Maven 正常打包 | 旧客户端返回 1073741824 |
| 不包含任何类的 JAR | 调用失败，根因类型为 NoClassDefFoundError |
| 包含 PageCounts 但只有 long 重载 | 调用失败，根因类型为 NoSuchMethodError |

反射调用外层会包装 InvocationTargetException。应检查 cause 的类型，不比对整个错误消息。

## 可运行代码

打开[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)，完成 starter 中 PackagedCompatibilityIT 的共享加载器和临时 JAR 生成。带类的夹具需把 class 文件写入对应的包路径，空夹具无需任何条目。把上一课的正例也切到共享加载器，确保三种产物的验证条件一致。

在 JDK 21 下启用测试，从仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/contribution -am clean verify
```

## 常见错误与排查

只有 long 重载的夹具若报告缺类，先检查 JAR 条目路径，再检查签名。空 JAR 若运行成功，则优先排查父加载器。不要修改正在验收的真实 JAR，夹具应在临时目录生成。

## 最佳实践及边界

验收报告应写清旧签名、交付物、覆盖的故障和实际测试结果。分页练习只验证一个公开入口与对应行为，不代表所有 API 或所有 Java 运行环境。

## 分级练习

- 基础：从报告确认 8 项单测和 3 项集成测试通过。
- 进阶：生成两种不兼容夹具，确认错误类型不同。
- 挑战：写一份可交接的发布记录，分别列出问题复现、签名保留、实际 JAR 验证和未覆盖范围。

## 面试与复习题

为什么运行期不能把已有的 int 参数自动转成 long 来匹配新方法？为什么测试构造负例时仍须使用相同的旧客户端？

## 本章总结

一场能被独立复核的贡献，从最小复现开始，以实际产物的正例和负例验收收尾。

## 下一步

把验收记录整理为[贡献指南](https://github.com/zhzhlit/java-from-zero-to-mastery/blob/main/CONTRIBUTING.md)中的 PR 验证说明，再比较课程路线图中其他方向的交付方式。
