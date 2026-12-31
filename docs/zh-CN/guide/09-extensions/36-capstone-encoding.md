---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 结业项目：UTF-8 输入兼容

## 学习目标

区分 UTF-8 文件开头的字节顺序标记（BOM）、文本内部的异常标记和无法解码的输入。

## 前置知识

完成[目录差异比较](./35-capstone-diff.md)，复习 [文件 I/O](../02-java-core/08-file-io.md)。

## 真实问题场景

两份目录打开后看起来完全一样，差异命令却显示首门课被删除又新增。原因是其中一份文件带有 UTF-8 BOM，旧实现把它留在了首个课程 ID 内。

## 原理与设计思想

UTF-8 BOM 的字节为 `EF BB BF`，解码后是 `U+FEFF`。只移除文件开头的一个标记，之后再校验 ID、标题和时长。第二个 BOM 或字段中的 BOM 属于数据错误，报告原始行号；无效 UTF-8 属于读取失败，不能继续比较或发布。

| 输入 | 预期 |
| --- | --- |
| 文件开头恰好有一个 BOM | 正常读取；发布时输出无 BOM 的 UTF-8 |
| 文件内部出现 BOM，或开头重复两个 BOM | 拒绝，退出码 3 |
| 字节序列不是合法 UTF-8 | 读取失败，退出码 4 |

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/capstone)修改 starter 的 CatalogImport.inspect，启用 CatalogImportTest 和 CatalogJarIT。使用 JDK 21，在仓库根目录执行：

```bash
(
  set -eu
  mvn -B -pl exercises/extensions/capstone/solution -am verify
  dir=$(mktemp -d)
  trap 'rm -rf "$dir"' EXIT
  jar=exercises/extensions/capstone/solution/target/catalog-capstone-solution-0.8.15-SNAPSHOT.jar
  printf 'a\tJava\t30\n' > "$dir/baseline.tsv"
  printf '\357\273\277a\tJava\t30\r\n' > "$dir/input.tsv"
  java -jar "$jar" --diff "$dir/baseline.tsv" "$dir/input.tsv"
  java -jar "$jar" "$dir/input.tsv" "$dir/live.tsv"
  cmp "$dir/baseline.tsv" "$dir/live.tsv"
)
```

预期差异计数均为 0，发布成功，且 `cmp` 返回 0。

## 常见错误与排查

不要在每行都删掉 BOM，也不要把解码错误读成替换字符后继续发布。前者会掩盖拼接文件时留下的异常标记，后者可能悄悄改变课程 ID 或标题。本课不自动识别 UTF-16 或其他编码。

## 分级练习

- 基础：对比有 BOM 和无 BOM 的等价输入，确认未产生课程差异。
- 进阶：把 BOM 放在第二行开头，确认拒绝并报告第 2 行。
- 挑战：准备无效 UTF-8，验证发布返回 4，原正式文件逐字节不变。

## 面试与复习题

为什么去掉文件前缀应发生在拆分字段和查重之前？内容校验出错与解码失败为何应使用不同退出码？

## 本章总结

编码兼容在输入边界处理。只接受明确允许的前缀，不替用户猜测文件编码。

## 下一步

将编码兼容、发布和回退放在一次[综合交付验收](./37-capstone-review.md)中，从交付文件复现完整流程。
