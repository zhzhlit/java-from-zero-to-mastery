# 学习日报的原子发布

[上一课](./06-daily-learning.md)遇到编号冲突会在打印前终止。但若用 `> daily.tsv` 保存结果，Shell 会在 Java 启动前截断已有文件。即使程序一行都没写，上一份日报也已经丢了。

## 交给程序发布

在仓库根目录用 Bash 和 JDK 21 运行。这里使用构建目录做实验，下一次 clean 会清除它，长期保存的日报应放在构建目录之外。

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
output="$module/solution/target/daily.tsv"
daily=io.github.javamastery.exercises.data.DailyLearning
java -cp "$module/solution/target/classes" "$daily" Asia/Shanghai "$output" < "$module/events.tsv"
cat "$output"
```

文件里有表头和两行日报，JAVA-BASICS 共 105 分钟，JAVA-CORE 共 60 分钟。两条坏行的诊断仍走标准错误。再次执行同一命令不会追加重复行。不提供目标路径时仍输出到终端。

## 验证失败后仍能读取旧结果

```bash
cp "$output" "$output.before"
head -n 1 "$module/events.tsv" |
  java -cp "$module/solution/target/classes" "$daily" Asia/Shanghai "$output"
echo $?
cmp "$output.before" "$output"
```

仅有表头的输入应触发 No valid events to publish，进程返回非零。cmp 应返回 0，表示旧文件逐字节不变。这里约定允许部分格式坏行，但没有有效事件时拒绝发布。输入和输出不要指向同一个文件。

## 从写入到可见

1. 汇总完成后检查报表非空。格式错误、编号冲突、输入失败各自沿用前两课的处理规则。
2. 用 Files.createTempFile 在目标目录生成独立文件，复用同一个 TSV 写出方法。关闭 writer 也可能失败，必须等它成功关闭后才能移动。
3. 使用 [Files.move](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/file/Files.html#move(java.nio.file.Path,java.nio.file.Path,java.nio.file.CopyOption...)) 请求 ATOMIC_MOVE。该模式下其他选项会被忽略，能否替换已有目标取决于文件系统实现。若不支持，向调用者报告失败，不先删除旧文件，也不降级为边复制边覆盖。
4. 失败后清理临时文件。如果清理也发生 I/O 错误，用 addSuppressed 保留它，让最初的写入或移动异常仍是主错误。

## 练习与边界

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)中实现 starter 的 DailyLearning.publish，解除 ReportPublicationTest 的禁用并执行：

```bash
mvn -B -pl exercises/extensions/data/starter -Dtest=ReportPublicationTest test
```

测试会把非空目录作为目标来触发移动失败。检查目录中的原文件是否完整、旁边是否残留临时文件。原子替换解决的是读者看到半成品的问题，不保证断电后的持久性，也不决定多个写入者谁有权覆盖最新结果。
