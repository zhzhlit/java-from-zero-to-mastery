---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：只读目录预检命令

## 学习目标

为可执行 JAR 增加 `--check`，让维护者在不访问目标路径的情况下验证待发布数据。

## 前置知识

完成[可执行 JAR 端到端验收](./30-capstone-acceptance.md)，理解目录格式和已有退出码。

## 真实问题场景

维护者收到一份目录文件，希望在审批前检查数据。用临时目标模拟发布会引入与数据无关的写权限和文件系统问题，而且会产生不需要的输出文件。

## 核心概念

| 退出码 | 预检结果 |
| --- | --- |
| 0 | 输入符合发布的数据要求，stdout 输出课程数量 |
| 2 | 调用参数缺失、多余、为空或路径非法 |
| 3 | 文件能读取，但内容无效或没有课程 |
| 4 | 文件读取失败 |

## 原理与设计思想

预检与发布共用 CatalogImport 的文件读取和行校验。预检分支只接收输入路径，不调用 CatalogPublication，也不检查目标目录。预检成功只代表本次读取的数据通过校验，不保证随后发布成功。发布时必须再次读取并验证，因为输入文件可能已经改变。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)完成 starter 的 CatalogCli.check，启用 CatalogCliTest 和 CatalogJarIT。使用 JDK 21，从仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/capstone/solution -am verify
dir=$(mktemp -d)
printf 'a\tJava\t30\n' > "$dir/catalog.tsv"
jar=exercises/extensions/capstone/solution/target/catalog-capstone-solution-0.8.15-SNAPSHOT.jar
java -jar "$jar" --check "$dir/catalog.tsv"
```

预期输出 `Validated courses: 1`，退出码为 0，且不生成发布文件。

## 常见错误与排查

`--check` 后只接一个输入路径。若发布的源文件恰好名为 `--check`，用 `./--check` 或绝对路径消除歧义。

## 分级练习

- 基础：用有效文件运行预检，确认目录中没有新增文件。
- 进阶：分别检查坏行、空文件和缺失文件，并核对退出码。
- 挑战：预检成功后改坏输入，再执行发布，验证已有目录不会被替换。

## 面试与复习题

为什么不通过“发布到临时文件”实现预检？为什么预检成功后还要在发布时再次校验？

## 本章总结

只读预检和原子发布共享数据规则，但承担不同职责：预检给出反馈，发布负责替换正式目录。

## 下一步

把预检用于[目录回退演练](./32-capstone-recovery.md)，验证已验收快照能恢复，坏快照不会覆盖当前目录。
