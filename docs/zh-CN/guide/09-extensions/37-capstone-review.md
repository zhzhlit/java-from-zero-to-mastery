---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：综合交付验收

## 学习目标

从交付包复现一次完整的目录更新，证明可以审查变化、发布候选版本、安全拒绝坏输入，并恢复已验收的版本。

## 前置知识

完成[目录回退](./32-capstone-recovery.md)、[独立验收交付 JAR](./33-capstone-delivery.md)、[版本差异](./35-capstone-diff.md)和 [UTF-8 输入兼容](./36-capstone-encoding.md)。

## 验收任务

上一版目录包含 Java 和 SQL 两门课。候选文件带 UTF-8 BOM，将 Java 时长从 30 改为 60、删除 SQL、加入 Git。使用同一个 JAR 完成以下验收：

| 步骤 | 必须观察到的结果 |
| --- | --- |
| 检查并发布基线 | 预检不创建正式文件；发布后文件按预期规范化，保存已验收快照 |
| 审查候选版本 | 差异显示新增 Git、删除 SQL、修改 Java；此时正式文件仍是基线 |
| 发布候选版本 | 正式文件与预期的无 BOM TSV 逐字节一致 |
| 尝试发布坏数据 | 退出码为 3，诊断指向第 3 行，正式文件保留候选版本 |
| 回退到已验收快照 | 预检和发布成功，正式文件及快照都与原基线字节一致 |

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)完成 starter 的 `verify-catalog.sh`。分别验证命令输出、进程退出码和文件字节，不在脚本中依赖 Maven 构建目录或源码。

在交付包解压后的目录使用 JDK 21 执行：

```bash
bash verify-catalog.sh catalog.jar
```

没有远端产物时，先在仓库根目录用 `mvn -B -pl exercises/extensions/capstone/solution -am verify` 构建，把 solution 的脚本及 JAR 一起放到空目录，并将 JAR 命名为 `catalog.jar`。预期只在全部检查成功后输出 `Delivered catalog JAR passed`。失败时先看脚本标记的阶段，再核对该阶段的进程输出和文件预期。

## 评审依据

提交时附上验收命令、JAR 对应的提交、实现的行为和已知限制。将本地执行结果与 GitHub Actions 运行结果区分开；能在本地运行不代表远端交付已发布。

验收覆盖的是一条代表性的单写者流程，不证明任意并发写入、断电后数据不丢失，也不保证外部消费者即时刷新。

## 分级练习

- 基础：在没有源码的目录跑通验收脚本。
- 进阶：故意换错候选文件的预期结果，确认报告明确定位失败阶段。
- 挑战：把一次失败和一次恢复的证据整理成可复现的交付记录，让另一位同学独立核验。

## 面试与复习题

为什么脚本需要同时断言退出码、标准输出和文件内容？为什么基线快照应从已发布的正式文件保存，而不是直接保留未规范化的输入？

## 本章总结

结业交付不仅要能生成新目录，也要能解释变化、保留已发布状态，并通过验证恢复到上一版。
