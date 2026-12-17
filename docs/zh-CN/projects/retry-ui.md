# 主项目实战：工作台统计重试

刷新按钮回答“现在是什么状态”，重试按钮则要求服务端重新处理一次任务。前者只读，后者会改变任务状态。网络中断时尤其要分清两者：浏览器没有收到响应，不代表服务器没有处理请求。

## 从失败到恢复

1. 按[失败统计任务重试](./stats-retry.md)定位并排除失败原因。工作台只在统计状态为 FAILED 且响应带有 `failedRevision` 时显示“重试统计”。
2. 点击后，`StatsLine` 暂时收起操作按钮，使用当前课程、失败版本和会话令牌提交一次 POST。请求不携带学习者名称，也不更新任何课节。
3. 若返回 202，任务已经入队；若返回 409，可能另一个标签页已经重试。两者都需要重新 GET，不能直接显示成功。后续沿用[限次轮询](./stats-ui.md)。
4. 请求超时或结果异常时，只保留刷新入口。先读取当前状态，再决定是否需要再次提交。会话失效则由登录组件接管。

## 两个容易忽略的场景

- **重复点击**：第一下点击时同步设置提交标志。Vue 尚未更新按钮的短暂窗口内，事件处理函数也能挡住第二次提交。跨标签页则仍需后端版本校验。
- **切换课程**：请求与当前进度共用取消信号。切换后旧请求不能触发新课程的轮询。取消只能阻止客户端继续等待，不能撤销已经提交的数据库更新。

## 练习

在 `flagship-project/course-manager-ui/src/starter/api.ts` 实现 `retryStats`，编码课程路径与版本参数，传入取消信号和 `X-CSRF-TOKEN`。只有该接口允许将 409 交回读取流程。启用 `starter: implement statistics retry`。

```bash
npm test --prefix flagship-project/course-manager-ui
npm run build --prefix flagship-project/course-manager-ui
```

检查契约测试里的模拟响应：202 和 409 后都不应由 API 客户端再发 POST，403 要报告会话失效，意外的 200 也不能当作重试确认。

下一步：[Redis Streams 统计消费](./stats-stream.md)。
