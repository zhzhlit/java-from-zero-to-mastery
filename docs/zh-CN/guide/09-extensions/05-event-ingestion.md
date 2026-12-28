# 学习事件导入与坏行隔离

准备统计每门课程的学习分钟数时，发现文件里既有零分钟记录，又有不存在的日期。整批丢弃会损失有效数据，直接忽略又无法解释报表差异。先建立一份能核对总数的导入记录。

## 跑一批样例

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/data)沿用主项目的课程编号，事件是合成数据，不是学员日志。在仓库根目录使用 JDK 21 和 Bash：

```bash
mvn -B -pl exercises/extensions/data/solution -am clean verify
module=exercises/extensions/data
java -cp "$module/solution/target/classes" io.github.javamastery.exercises.data.EventImport \
  < "$module/events.tsv" > "$module/solution/target/clean.tsv"
cat "$module/solution/target/clean.tsv"
```

成功输出的文件只有表头和 e1、e3、e5。诊断信息走标准错误，不会混入清洗后的 TSV：

```text
line=3 reason=MINUTES
line=5 reason=TIMESTAMP
accepted=3 rejected=2
```

五条数据等于三条接收加两条拒绝。行号从表头算起，第 3 行是 e2，不是 e3。保留原始文件才能根据行号找回问题记录。

## 约定输入格式

使用不带 BOM 的 UTF-8 文本。表头严格按下表顺序，列间一个制表符，每行一条记录，不支持引号转义或字段内换行。

| 字段 | 规则 | 拒绝原因 |
| --- | --- | --- |
| event_id | 1 至 32 个 ASCII 字母、数字、下划线或短横线 | EVENT_ID |
| course_code | 同样的字符限制，不检查课程是否已创建 | COURSE_CODE |
| occurred_at | ISO 日期时间，必须提供偏移量或 Z | TIMESTAMP |
| minutes | 1 至 1440 的十进制正整数，不接受前导零 | MINUTES |

先检查列数，不为四列记 COLUMNS，再从左到右只报告第一个字段错误。用 `split("\\t", -1)` 保留末尾空列，才能区分缺少第四列和第四列为空。空行也参与计数。

## 从输入流到两条输出流

EventImport.read 先检查表头，再把 BufferedReader 交给 readRows。每读一行就把合法事件交给接收函数，或把行号和原因交给拒绝函数。不加载整份文件，内存仍受到最长单行和接收函数实现的影响。

第一条时间 `2026-01-02T00:15:00+08:00` 归一化为 `2026-01-01T16:15:00Z`。两者是同一瞬间，日历日期却不同。按天统计前还要明确业务时区。当前步骤不去重，同一个事件重复出现两次仍会输出两次。

表头错误、输入读取中断或接收函数失败都应中止任务。中断前可能已经输出部分记录，不能因为文件存在就把它当作完整结果。脚本应先确认进程成功退出，再使用输出。

## 动手练习

实现 starter 的 EventImport.readRows，解除 EventImportTest 的禁用标记，再执行：

```bash
mvn -B -pl exercises/extensions/data/starter -am clean verify
```

试着把一条有效记录的分钟数留空，保留最后一个制表符，观察原因是否仍为 MINUTES。再交换表头两列，这次整个任务应失败，不能按错位字段继续导入。
