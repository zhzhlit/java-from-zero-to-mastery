# 主项目实战：课程向量检索与拒答

[上一课](./lesson-evaluation.md)里，“数组下标”能命中，“数组索引从几开始”却漏答了。本课保留原有短语检索，只有在没有结果时才尝试向量检索。两条路径都返回讲义原文和出处，不生成新答案。

## 先看检索结果

按[原文检索课](./lesson-retrieval.md)的命令重新打包并启动 Web，然后执行：

```bash
url=http://127.0.0.1:8080/api/courses/catalog/answers
curl -fsSG --data-urlencode 'q=数组索引从几开始' "$url"
curl -fsSG --data-urlencode 'q=创建断点设置条件' "$url"
curl -fsSG --data-urlencode 'q=数组下标从星际航行开始' "$url"
```

第一条应与“数组下标”返回相同的[数组讲义](../guide/01-getting-started/06-arrays.md)原文。第二条应定位到[断点管理](../guide/01-getting-started/08-debugging-with-intellij-idea.md)里创建断点和设置条件的说明。第三条虽有部分相同词语，但应返回 `found=false` 和空引用。

## 从文字到向量

1. 只在向量路径中把“索引”替换为“下标”，再用 CJKAnalyzer 分词去重。原文和短语索引保持不变。这个别名只适合当前入门语料，扩展到数据库课程时不能照搬。
2. 每个词项按 `Math.floorMod(term.hashCode(), 512)` 找到槽位，置为 1。讲义与问题使用同一套规则。空词集不建向量，避免零向量无法计算余弦相似度。
3. 两个二值向量的余弦相似度等于共同非零槽位数除以两者非零槽位数乘积的平方根。Lucene 据此从向量索引取最多五个候选。
4. 不同词项可能落到同一槽位。因此还要重新分词，按真实词项求交集。交集至少有四个词项，且覆盖问题去重词项的三分之二才返回。没有合格候选就拒答。

这是基于特征哈希的词项向量，不是训练得到的语义嵌入。调换词序可能不影响向量，否定句也可能被误判。四个词项和三分之二是教学用的起始阈值，不是置信度。每条非空向量的原始浮点数据为 512 × 4 字节，实际成本还包括索引结构。没有远程请求或模型费用。

## 练习与验证

在 Web starter 完成上一课后，实现 `LessonVectors.embed` 和 `find`。在 `LessonAnswers` 中用已有 analyzer 构造一个 LessonVectors，在写入每条文档前调用 `vectors.index(doc, line)`。短语无结果时调用 `vectors.find(searcher, phrase)`，返回 null 时沿用 UNKNOWN，否则复用原有引用还原逻辑。解除 `LessonVectorsTest` 禁用后，把下面的 solution 改成 starter 验证。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=LessonAnswersTest,LessonVectorsTest,LessonEvaluationTest test
```

同一组六题中，命中、要点齐全和引用正确均从 3/4 变为 4/4，正确拒答保持 2/2。原改写题仍按旧题库统计，另由 `LessonVectorsTest` 强制检查命中和出处。题库参与了规则设计，不能用这六题证明泛化能力。再找一条未参与调参的问题，记录实际原文和出处，并判断是否真的回答了问题。
