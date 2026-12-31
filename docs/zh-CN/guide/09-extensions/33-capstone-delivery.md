---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：独立验收交付 JAR

## 学习目标

验证 CI 实际交付的 JAR，而不是在验收作业里重新构建一个文件。

## 前置知识

完成[目录发布回退演练](./32-capstone-recovery.md)，了解[分层 CI 门禁](../08-microservices-cloud-native/15-layered-ci-gates.md)。

## 真实问题场景

构建目录中的 JAR 通过了测试，上传阶段仍可能拿错模块或交付一个需要额外依赖的文件。使用者只拿到下载包，因此还要从下载包出发重跑关键流程。

## 原理与设计思想

`verify-java` 验证后上传以提交 SHA 命名的 `catalog-jar-<SHA>`，其中只有 `catalog.jar` 和验收脚本。`verify-catalog-delivery` 在独立作业中下载同一次运行的产物，用 JDK 21 直接运行 JAR，不检出源码，也不依赖 Docker。最终 `verify` 会检查这个作业是否成功。

脚本在临时目录里构造输入，验证预检不创建目标文件、发布结果符合预期，以及坏输入被拒绝后已发布的文件字节不变。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)补齐 starter 的验收脚本。要复现 CI 的使用者视角，取同一 CI 运行中的产物，解压后从该目录执行：

```bash
bash verify-catalog.sh catalog.jar
```

没有远端产物时，可以先用 JDK 21 运行 `mvn -B -pl exercises/extensions/capstone/solution -am verify`，再把 solution 的打包 JAR 和 `verify-catalog.sh` 一起放到空目录。将 JAR 文件作为脚本的唯一参数。预期输出 `Delivered catalog JAR passed`。

## 常见错误与排查

如果找不到产物，先确认对应的 CI 运行及其提交 SHA，再核对构建作业是否成功、产物是否过期。只有脚本通过才能证明下载到的文件可以完成这组操作，上传完成不是验收结论。

## 分级练习

- 基础：在不含源码的目录运行验收脚本。
- 进阶：传入不存在的路径或非 JAR 文件，确认脚本返回非零。
- 挑战：说明统一门禁如何区分 Java 构建失败、产物下载失败和 JAR 执行失败。

## 面试与复习题

交付验收为什么不应该重新构建？提交 SHA 在这里能关联什么，又不能证明什么？

## 本章总结

将构建、上传和使用者验收分开。用实际下载的产物通过检查，再将结果纳入发布门禁。

## 下一步

从单进程验收进一步检查[发布期间的并发读取](./34-capstone-visibility.md)。
