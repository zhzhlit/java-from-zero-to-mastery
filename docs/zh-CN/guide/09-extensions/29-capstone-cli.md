---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：可执行目录发布命令

## 学习目标

把目录发布封装为可执行 JAR，为脚本和人工调用提供可区分的退出码与诊断。

## 前置知识

完成[原子发布课程目录](./28-capstone-publish.md)，复习[命令行工具交付验收](./04-jar-cli-review.md)。

## 真实问题场景

维护者需要在定时任务中更新目录。若所有失败都返回同一退出码，脚本就无法区分“输入需要修改”和“文件暂时读不到”。

## 核心概念

退出码用于流程控制，标准输出用于成功结果，标准错误用于诊断。业务拒绝不等同于读写故障。

| 退出码 | 含义 |
| --- | --- |
| 0 | 发布成功 |
| 2 | 参数数量错误、空参数或非法路径 |
| 3 | 数据校验失败或目录为空 |
| 4 | 读取、写入或移动文件发生 I/O 错误 |

## 原理与设计思想

CatalogCli.run 接收参数和两个输出流，返回退出码，可在测试进程中直接调用。main 才负责 System.exit。CLI 不复制预检和发布逻辑，只把既有结果转换为命令输出。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)完成 starter 并启用 CatalogCliTest。使用 JDK 21，在仓库根目录打包 solution：

```bash
mvn -B -pl exercises/extensions/capstone/solution -am package
dir=$(mktemp -d)
printf 'a\tJava\t30\n' > "$dir/input.tsv"
java -jar exercises/extensions/capstone/solution/target/catalog-capstone-solution-0.8.15-SNAPSHOT.jar "$dir/input.tsv" "$dir/live.tsv"
```

预期退出码 0，输出 `Published courses: 1`，并生成临时目录下的 live.tsv。

## 常见错误与排查

路径中包含空格时要用引号包住整个参数。若提示 JAR 没有入口，检查是否打了 solution 以及 manifest 的 Main-Class。测试不要直接调用 main，否则可能结束整个 Maven 测试进程。

## 最佳实践及边界

调用方应按退出码分流，不要依赖诊断文字的完整格式。此命令不自动重试、不创建目标父目录，也不改变上一课的非空发布约束。

## 分级练习

- 基础：用正确路径执行 JAR，核对生成的 TSV。
- 进阶：故意传入坏行、空文件和不存在的路径，核对退出码。
- 挑战：在已有目录的情况下输入坏行，用文件对比工具验证正式文件未改变。

## 面试与复习题

为什么需要把 run 与 main 分离？为什么坏数据不能只输出诊断却仍返回 0？

## 本章总结

可执行 JAR 应把领域结果转换成稳定的进程契约，并让调用方能区分可修正的输入问题和基础设施故障。

## 下一步

将[可执行 JAR 的退出码和目标文件检查](./30-capstone-acceptance.md)纳入发布验收。
