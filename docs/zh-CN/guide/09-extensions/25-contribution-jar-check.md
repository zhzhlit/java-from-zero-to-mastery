---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 开源协作：用发布 JAR 验证旧客户端

## 学习目标

在构建交付物后，用真正要发给用户的 JAR 验证旧客户端，而不只测试编译目录。

## 前置知识

完成[第 135 课](./24-contribution-binary-check.md)，并了解 Maven 的 test、package、verify 阶段。

## 真实问题场景

单元测试从 target/classes 加载类。若打包配置误排除某个类，测试可能仍通过，但用户换上新 JAR 后会遇到加载错误。

## 核心概念

把“源码编译成功”“JAR 已生成”“消费者可以运行”作为三条独立证据。PackagedCompatibilityIT 使用 Maven Failsafe，在打包之后运行；只执行 test 不会运行该检查。

## 原理与设计思想

分开三个位置：旧签名桩只用于编译；客户端字节码单独加载；新版 PageCounts 只能来自 JAR。库加载器的父级使用平台类加载器，避开测试运行器已加载的项目类。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)完成 starter 的 PackagedCompatibilityIT：检查 JAR 路径，复用旧客户端编译步骤，创建只包含 JAR 的加载器并执行断言。解除禁用后用 JDK 21 运行：

```bash
mvn -B -pl exercises/extensions/contribution -am clean verify
```

查看各模块 target/failsafe-reports 中的 PackagedCompatibilityIT 报告。完成所有练习后，每个模块应有 8 项单测和 1 项集成测试通过。

## 常见错误与排查

没有报告时检查是否只跑了 test，或仍保留 Disabled。若能通过只包含空目录的加载器运行，说明类可能是从 Maven 测试类路径加载的，检查父加载器。若报类找不到，先核对实际 JAR 的条目，而不是把 target/classes 加回运行路径。

## 最佳实践及边界

本练习只验证无运行时依赖的分页库。对有依赖的库，应按用户实际的安装方式准备依赖，并验证对应产物；不要让测试环境额外提供的类掩盖漏打包问题。

## 分级练习

- 基础：分别运行 test 和 clean verify，比较生成的报告。
- 进阶：完成隔离加载，只允许新版库从 JAR 提供 PageCounts。
- 挑战：在临时副本里换成不含 PageCounts 的 JAR，确认验收失败，再恢复正确产物。

## 面试与复习题

为什么 JAR 存在不是兼容证据？如果把测试运行器设为库加载器的父级，会出现什么误判？

## 本章总结

兼容性验收应在与消费者一致的产物边界上运行。独立的 JAR 测试能发现编译目录测试看不到的问题。

## 下一步

在交付说明里同时记录版本、验收命令和所验证的产物，不把单测通过写成已验收发布包。
