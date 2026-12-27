# 主项目实战：学习助手复核记录与统计

“局部变量”命中 Variables 和 Frames，自动检查通过。可如果读者想知道变量的作用域，这一行只告诉他怎样调试。怎样把“关键词出现过”和“解决了读者的问题”分开记录？

## 导出六道标准题

在仓库根目录使用 Bash 和 JDK 21，复用[检索评估题库](./lesson-evaluation.md)。不需要启动 Web 或登录。复核程序直接调用测试进程中的检索与讲解代码，只处理固定公开样例，不读取用户记录。

```bash
module=flagship-project/course-manager-web/solution
mkdir -p .course-manager
file="$PWD/.course-manager/review-$(git rev-parse --short HEAD).json"
mvn -B -pl "$module" '-Dtest=AssistantReviewTest#review' test \
  "-Dreview.revision=$(git rev-parse HEAD)" "-Dreview.export=$file"
```

使用干净的工作树，让提交号对应实际代码。文件保存在 Git 忽略的目录中，不会被 Maven clean 清除。已有同名文件时导出会失败，请给新一轮换文件名，保留旧记录。

默认不连接模型。四条命中和两条拒答共六条原文复核任务，四条命中未生成讲解，讲解待审数为零。要测试[本机模型](./lesson-rag.md)，换一个导出文件名，再在导出命令中增加 `-Dreview.port=8081 -Dreview.model=local`，替换成实际端口与模型名。每题顺序执行，只有命中时才发送原文，每次最多等待五秒。

## 逐题核对

打开 JSON，保留原始导出备份。不要修改题目、要点、原文、模型输出或自动得分。只填写以下两个字段：

- `evidenceReview`：按 `question` 和 `points` 核对原文是否切题，打开该版本的 `source.path` 定位到 `source.line`。域外题检查是否明确拒答且没有虚构引用。
- `explanationReview`：只对实际生成的文字评分。对照原文检查是否有错误、遗漏或无依据的补充。没有讲解时保留 null，不能按通过处理。

每个评审对象初始均为 PENDING。确认后将 verdict 改为 PASS 或 REVISE，填写 reviewer（复核人代号）、date（实际日期，格式 YYYY-MM-DD）和 reason（具体理由）。例如，若讲解声称“最后一个下标是数组长度”，即使引用正确，讲解也应判为 REVISE，并指出上限应为 length - 1。

## 回读与统计

```bash
mvn -B -pl "$module" '-Dtest=AssistantReviewTest#review' test "-Dreview.check=$file"
```

在同一源码版本回读，不重新调用模型。查看 Summary 中的 evidence 和 explanations，各自统计待审、通过、需修改。unavailable 是命中了原文却没有生成讲解的数量，不包含域外拒答。缺题、题序不一致、自动得分与当前讲义不符、已评但缺少理由都会导致检查失败。

**构建通过不等于人工通过。** 待审和需修改都是合法记录。核对版本和原始备份仍由复核人负责；工具不验证复核人身份，也不证明文件未经改动。不要把包含个人信息的复核文件提交到公开仓库。

## 练习

在 Web starter 完成检索、评估和讲解练习后，实现 `AssistantReview.summarize`，解除 `AssistantReviewTest` 的禁用。先验证未生成的讲解不计入待审，再检查同一题可以原文通过、讲解需修改。

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=AssistantReviewTest test
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=AssistantReviewTest test
```
