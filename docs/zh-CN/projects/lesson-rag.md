# 主项目实战：基于讲义的本地模型讲解

“数组索引从几开始”可以在[向量检索](./lesson-vectors.md)中找到讲义原文。能否让模型把这句话讲得更易懂，同时让学习者分清教材和模型的说法？

本课实现一个受限的检索增强生成（RAG）接口：问题用于选取原文，生成任务固定为“解释这一段”。模型只看到一行公开资料，不看到学习者的问题。因此它不是多轮聊天，也不能保证回答了提问者的真实意图。

## 不装模型也能做的实验

按[双账号模式](./learner-sessions.md)启动 Web，使用默认 Vite 代理启动工作台并登录。在工作台页面的浏览器控制台执行以下示例。请求由 Vite 转发给 Web，不经过课程网关；不要启用跨域直连模式。

```js
async function explain(question) {
  const base = '/api'
  const options = { credentials: 'include' }
  const { csrf } = await (await fetch(base + '/session', options)).json()
  const response = await fetch(base + '/courses/catalog/explanations', {
    ...options,
    method: 'POST',
    headers: { 'Content-Type': 'text/plain;charset=UTF-8', 'X-CSRF-TOKEN': csrf },
    body: question
  })
  if (!response.ok) throw new Error('HTTP ' + response.status)
  return response.json()
}
console.log(await explain('数组索引从几开始'))
console.log(await explain('星际航行'))
```

第一题返回 `DISABLED`，查看 `evidence.text` 和 `evidence.source`。第二题返回 `NOT_FOUND`，没有引用。两题的 `explanation` 均为 null。单人模式不注册此接口，原有公开 GET 检索不触发生成。

## 接入本机模型

已有可信本地推理服务时，在启动 Web 的命令末尾追加以下参数，把端口和模型名换成实际值，再登录重试：

```text
--course.model.port=8081 --course.model.name=local --course.model.budget-ms=5000
```

服务须在 `127.0.0.1` 对应端口接受 `POST /v1/chat/completions`，支持非流式 messages、model、max_tokens 请求，并返回如下结构（示例，不代表模型实测）：

```json
{"choices":[{"finish_reason":"stop","message":{"content":"第一个元素的下标是零。"}}]}
```

- **提示词与上下文**：system 要求仅依据资料做一句中文解释，证据不足输出 UNKNOWN。user 消息只放原文，最多 500 个 Java 字符单元。字符数不等于 token 数，部署时还要为提示词和最多 128 个输出 token 留出窗口。
- **权限与隐私**：登录后使用当前会话的 CSRF 令牌。学习记录、问题、Cookie 和引用路径不发给模型。只使用可信、不会向外转发的本机服务，不输入敏感数据。
- **成本与降级**：每个 Web 实例最多同时等待一个模型请求，忙时返回 BUSY，不排队、不重试。默认等待五秒，超时、请求失败、截断、无效内容或 UNKNOWN 返回 UNAVAILABLE。取消等待不保证推理已停止，仍可能消耗算力。并发限制不等于用户配额。
- **人工核对**：GENERATED 只表示收到了符合格式的文本。把讲解当纯文本显示，引用只取自 evidence。逐句对照原文，检查有没有编造例外或误解边界；不一致时以教材为准。提示词不能保证事实正确。

## 练习

完成 Web starter 的检索后，实现 `LessonExplanation.generate`，只传入原文，限制等待时间并检查结束原因。解除 `LessonExplanationTest` 禁用后分别运行：

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=LessonExplanationTest test
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=LessonExplanationTest,LearnerSessionTest test
```

测试用临时 HTTP 服务模拟正常返回、截断、拒答、异常数据和响应体停顿，不验证真实模型的教学质量。用[评估题库](./lesson-evaluation.md)记录模型名、题目、原文、讲解及复核结论，不能把引用正确当成讲解正确。
