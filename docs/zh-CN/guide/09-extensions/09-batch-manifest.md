# 批次清单与数据质量校验

[上一课](./08-batch-replay.md)保证了同一组输入调换顺序后结果不变。但如果命令行少传了 late.tsv，程序仍能成功，只是核心课少算了 15 分钟。把预期输入写进清单，就能区分“本批没有补传文件”和“应该送达的补传文件丢了”。

## 清单是上游约定

[练习目录](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)中的 batch.tsv 使用 UTF-8 和制表符。第一行是固定表头，其余每行一条规则：

| file | rows | max_rejected |
| --- | ---: | ---: |
| events.tsv | 5 | 2 |
| late.tsv | 2 | 0 |

文件名相对于清单目录解析，只接受由英文字母、数字、短横线、下划线组成的基本名和 .tsv 后缀。文件名不能重复，不能使用子目录、符号链接或清单自身。输出不得覆盖清单或输入文件。

rows 是不含表头的物理数据行数，范围 1 至 999999999。max_rejected 为非负整数，必须小于 rows，两列都不使用前导零。空清单、空行和列数错误都不能发布。空行在事件文件里则是一条格式坏行。

## 先核对输入，再看日报

在仓库根目录使用 JDK 21 和 Bash，把样例复制到临时目录，避免改动原始数据：

```bash
module=exercises/extensions/data
mvn -B -pl "$module/solution" -am clean verify
work=$(mktemp -d)
cp "$module"/{events,late,batch}.tsv "$work/"
batch=io.github.javamastery.exercises.data.BatchManifest
java -cp "$module/solution/target/classes" "$batch" Asia/Shanghai "$work/daily.tsv" "$work/batch.tsv"
cat "$work/daily.tsv"
```

第一份文件接收 3 行、拒绝 2 行；第二份接收 2 行、拒绝 0 行。每份文件的接收数加拒绝数都等于 rows，且拒绝数没有超过本文件的上限。接收的 5 行里有 1 条重复事件，所以日报只有 4 个事件，合计 180 分钟。

## 模拟文件截断

```bash
cp "$work/daily.tsv" "$work/before.tsv"
head -n 2 "$module/late.tsv" > "$work/late.tsv"
java -cp "$module/solution/target/classes" "$batch" Asia/Shanghai "$work/daily.tsv" "$work/batch.tsv"
echo $?
cmp "$work/before.tsv" "$work/daily.tsv"
```

补传文件仍有正确表头和一条合法数据，但实际 1 行与预期 2 行不符。程序应返回非零，指出 late.tsv 的实际行数与期望值。cmp 应成功，说明旧日报未被替换。

## 动手练习

在 starter 完成前几课，再实现 BatchManifest.run。把单文件读取逻辑从 BatchReplay 中提取出来，每份文件只读取一次，返回 EventImport.Totals。所有文件共享一个批次对象，逐文件核对实际行数与坏行上限。任何一项失败都要中止，不能先发布再检查。

解除 BatchManifestTest 的禁用后执行：

```bash
mvn -B -pl exercises/extensions/data/starter -Dtest=BatchManifestTest test
```

清单应由上游独立提供。如果从收到的残缺文件反推预期行数，检查就失去了意义。清单也不能识别行数相同但内容被替换的情况，或发现清单本身漏列的文件。
