---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：比较两版课程目录

## 学习目标

按课程 ID 比较基线和候选目录，在不发布的情况下识别新增、删除和修改。

## 前置知识

完成[只读目录预检](./31-capstone-check.md)，理解 [Map 与 Set](../02-java-core/06-collections.md)的用途。

## 真实问题场景

一份候选目录通过格式校验，但漏掉了两门仍在用的课程。只知道总行数无法定位问题，维护者需要在发布前看到具体变化。

## 原理与设计思想

两份文件先经过同样的行校验和规范化。以课程 ID 为键索引基线，再遍历候选目录：不存在的键是新增，已有键的标题或时长变化是修改。最后仍留在索引中的基线课程是删除。整个比较平均只需线性时间；新增和修改按候选文件顺序，删除按基线文件顺序，不依赖 Map 的迭代顺序。

课程重新排序不算内容修改；但如果下游依赖发布顺序，仍应单独审查顺序变化。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)完成 CatalogDiff 和命令入口，然后启用相关测试。使用 JDK 21，在仓库根目录执行：

```bash
(
  set -eu
  mvn -B -pl exercises/extensions/capstone/solution -am verify
  dir=$(mktemp -d)
  trap 'rm -rf "$dir"' EXIT
  printf 'a\tJava\t30\nb\tSQL\t45\n' > "$dir/baseline.tsv"
  printf 'c\tGit\t20\na\tJava\t60\n' > "$dir/candidate.tsv"
  jar=exercises/extensions/capstone/solution/target/catalog-capstone-solution-0.8.15-SNAPSHOT.jar
  java -jar "$jar" --diff "$dir/baseline.tsv" "$dir/candidate.tsv"
)
```

预期输出 `added=1 removed=1 updated=1`，并依次列出新增 `c`、删除 `b` 和修改 `a`。

## 常见错误与排查

参数有误返回 2，任何一份目录为空或校验不通过返回 3，文件无法读取返回 4。只有两份目录都通过时才会输出差异。若待发布输入文件恰好叫 `--diff`，用 `./--diff` 或绝对路径调用原来的发布命令。

## 最佳实践及边界

差异报告用于人工复核，不锁住文件，也不授权发布。比较后任一文件仍可能变化，正式发布会重新预检数据。

## 分级练习

- 基础：让两份文件只改变行顺序，确认差异为空。
- 进阶：修改一门课程的时长，再删除另一门，核对 ID 和计数。
- 挑战：让候选目录出现重复 ID，验证没有部分差异输出。

## 面试与复习题

为什么不按行号匹配两个文件？课程 ID 改名为什么表现为一次删除和一次新增？

## 本章总结

用稳定的标识比较业务内容，而不把文本顺序或格式变化误判为课程更新。

## 下一步

处理[UTF-8 文件开头的 BOM](./36-capstone-encoding.md)，避免不可见的前缀改变首个课程 ID。
