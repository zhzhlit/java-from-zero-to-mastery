---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：目录发布回退演练

## 学习目标

在发布前保留已验收目录的快照，通过同一个 JAR 原子恢复，并用字节比较证明恢复成功。

## 前置知识

完成[只读目录预检命令](./31-capstone-check.md)和[可执行 JAR 端到端验收](./30-capstone-acceptance.md)。

## 真实问题场景

新版目录格式合法，却写错了课程时长。预检不会知道业务上该填多少，维护者需要恢复上一版，而不是直接把快照拷贝到正在被读取的正式路径。

## 原理与设计思想

快照来自上一版已发布、已核对的目录，而不是一次未知来源的导出。回退时先用 `--check` 检查快照，再用原来的发布命令恢复。发布依旧重新读取和校验数据，并用原子移动替换正式文件；坏快照不能覆盖现有版本。

目录由同一位维护者操作。真实环境中先暂停其他发布任务，再抓取快照或执行回退。回退不会回收已被下游读取的数据，也不会自动刷新外部缓存。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)完成 starter 中 CatalogJarIT 的发布断言。完成前几课后，启用测试并把 Maven 命令中的 `solution` 换成 `starter`。

使用 JDK 21，在仓库根目录依次运行以下命令。演练只写临时目录：

```bash
(
  set -eu
  mvn -B -pl exercises/extensions/capstone/solution -am verify
  dir=$(mktemp -d)
  trap 'rm -rf "$dir"' EXIT
  jar=exercises/extensions/capstone/solution/target/catalog-capstone-solution-0.8.15-SNAPSHOT.jar
  printf 'a\tJava\t30\n' > "$dir/first.tsv"
  java -jar "$jar" "$dir/first.tsv" "$dir/live.tsv"
  cp "$dir/live.tsv" "$dir/approved.tsv"
  printf 'a\tJava\t60\n' > "$dir/next.tsv"
  java -jar "$jar" "$dir/next.tsv" "$dir/live.tsv"
  java -jar "$jar" --check "$dir/approved.tsv"
  java -jar "$jar" "$dir/approved.tsv" "$dir/live.tsv"
  cmp "$dir/approved.tsv" "$dir/live.tsv"
)
```

最后的 `cmp` 应无输出并返回 0。只有读取自发布结果的规范 TSV 快照才适合用字节一致验收；一份未经发布、使用不同换行符的输入会被规范化。

## 常见错误与排查

不要用退出码 0 代替恢复结果比对。若发布返回 3，检查快照的行号诊断；返回 4 时检查文件、权限和目标文件系统，不能改用非原子覆盖绕过错误。

## 分级练习

- 基础：演练回退，比较快照和正式文件。
- 进阶：损坏快照后再尝试回退，确认退出码为 3、正式文件字节不变。
- 挑战：写出何时停止发布、如何确认恢复和何时恢复下游消费的检查清单。

## 面试与复习题

格式正确的目录为什么也可能需要回退？为什么恢复时应重新走发布规则，而不是直接覆盖目标文件？

## 本章总结

预检避免误用损坏快照，原子发布保护正式路径，字节比较提供独立的恢复证据。

## 下一步

从使用者的环境[独立验收交付 JAR](./33-capstone-delivery.md)，确认下载下来的文件可以直接运行。
