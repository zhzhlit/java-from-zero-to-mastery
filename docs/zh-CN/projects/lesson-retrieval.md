# 主项目实战：课程原文检索与引用

学习者问“什么是值传递？”，怎样让他直接核对讲义中的解释？先从检索开始。这里复用[课程搜索](./course-search.md)用过的 Lucene，返回一行原文，不调用大模型。这是后续检索增强生成的对照版本，不能把检索命中率当作生成答案的正确率。

## 运行与核对

用 JDK 21 在仓库根目录运行 Web，不需要 Redis、独立目录进程或 API 密钥。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am clean verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

另开终端，分别请求命中和未命中场景：

```bash
curl -fsSG --data-urlencode 'q=数组下标' http://127.0.0.1:8080/api/courses/catalog/answers
curl -fsSG --data-urlencode 'q=什么是值传递？' http://127.0.0.1:8080/api/courses/catalog/answers
curl -fsSG --data-urlencode 'q=星际航行' http://127.0.0.1:8080/api/courses/catalog/answers
```

第一条应定位到[数组](../guide/01-getting-started/06-arrays.md)的“下标、长度与遍历”。根据 `source.path` 打开构建时的仓库文件，按从 1 开始的 `source.line` 查找原文并与 `text` 比较。第二条应能查到[方法](../guide/01-getting-started/05-methods.md)中关于引用值的说明。第三条返回 `found=false` 和 `source=null`，不是伪造引用。空白或超过 100 个 Java 字符单元的问题返回 400。

## 检索链路

1. Maven 把入门目录的八篇 Markdown 放入 JAR 的 lessons 目录。启动时读取打包资源，不接受调用者指定路径。修改讲义后需重新构建。
2. 按标题记录章节，跳过围栏代码、复习题、练习等内容，保留正文中的行内代码。这个逐行解析器只适用于当前讲义格式，不是通用 Markdown 解析器。
3. 索引正文，同时保存课名、章节、文件名与行号。检索时去掉简单问句外壳，使用 CJKAnalyzer 分词和短语查询，取排名第一的命中。
4. 引用从同一条索引记录读取。检索不到就明确提示换关键词，不编造解释。

## 动手练习

在 Web starter 的 `LessonAnswers.answer` 中补齐短语查询、无匹配处理和引用还原。解除 `LessonAnswersTest` 的禁用标记。使用网关时，在网关 starter 的 Route 中允许 GET /api/courses/catalog/answers 并保留查询参数，不允许 POST。

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=LessonAnswersTest test
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=LessonAnswersTest test
```

## 边界与复盘

接口只检索公开入门课程，不读取学习记录、账户或私有文档。问题放在 URL 中，可能保留在浏览器历史和访问日志，不要输入个人信息、凭据或内部材料。本地检索没有模型调用费用，但索引消耗内存，查询消耗 CPU。

试着将“数组下标”改成“数组位置从几开始”。短语不重合时，意思相近也可能找不到答案。反过来，命中一句原文也不保证它完整回答了问题。如何分别评估召回、引用准确性和拒答质量？
