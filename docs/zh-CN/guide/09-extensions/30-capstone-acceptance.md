---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：可执行 JAR 端到端验收

## 学习目标

用 Maven Failsafe 验收实际打包的 JAR，核对进程退出码、输出流和目标文件。

## 前置知识

完成[可执行目录发布命令](./29-capstone-cli.md)，了解 Maven 的 `package` 和 `verify` 阶段。

## 真实问题场景

直接调用 CatalogCli.run 的测试可以全部通过，但如果 JAR 忘记声明 Main-Class，定时任务仍然无法运行。发布前要验证交付的文件，而不是只验证源码中的方法。

## 核心概念

| 场景 | 退出码 | 验收重点 |
| --- | --- | --- |
| 相对路径含空格、输入有效 | 0 | stdout 有发布数量，stderr 为空，原目录被规范化的 TSV 替换 |
| 第二行输入无效 | 3 | stderr 标出行号，原目录字节不变 |
| 参数缺失 | 2 | stderr 给出用法，stdout 为空 |
| 输入文件不存在 | 4 | stderr 给出 I/O 诊断，不创建目标文件 |

## 原理与设计思想

Failsafe 在打包后运行 CatalogJarIT。每个测试在自己的临时目录用 ProcessBuilder 启动 JDK 21 的 `java -jar`；参数逐个传入，不经过 shell。输出分别重定向到文件，以免子进程写满管道后无法退出。等待有超时，未退出的子进程会被清理。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)实现 starter 的启动逻辑。完成前面三课后，移除 CatalogJarIT 上的 `@Disabled`，将以下命令中的 `solution` 换成 `starter` 运行。

```bash
mvn -B -pl exercises/extensions/capstone/solution -am verify
```

本课包含 4 项发布验收，报告位于 solution 的 `target/failsafe-reports`。后续课程会继续增加验收用例。

## 常见错误与排查

只跑 `mvn test` 不会运行 Failsafe。若测试找不到 JAR，检查是否从 Maven 运行 `verify`，以及 `catalog.jar` 是否指向当前模块的打包产物。

## 最佳实践及边界

端到端验收覆盖脚本能看到的行为，数据校验规则仍由单元测试细查。比较失败前后的原始字节，避免按行比较掩盖换行符改动。

## 分级练习

- 基础：完成进程启动，检查成功时的输出和退出码。
- 进阶：保留含空格的文件名，验证参数传递不依赖 shell 引号。
- 挑战：在一次拒绝后改正输入，验证再次执行能替换原目录。

## 面试与复习题

为什么单元测试通过不能证明 JAR 可执行？为什么验收应分别查看 stdout 和 stderr？

## 本章总结

以实际 JAR、可区分的退出码和确切的文件结果作为交付验收依据。

## 下一步

在正式写入前运行[只读目录预检](./31-capstone-check.md)，区分数据问题和发布环境问题。
