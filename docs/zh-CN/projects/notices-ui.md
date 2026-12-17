# 主项目实战：工作台结课通知

课程列表只展示当前搜索结果，结课通知却属于整个账号。即使搜索不到已学完的课程，也应该能看到那次结课记录。因此通知组件独立请求 [异步结课通知](./completion-notices.md)，不从当前页推断结课状态。

## 读取一次快照

按 [Vue 课程工作台](./course-manager-ui.md) 启动前后端，打开浏览器网络面板。

1. 展开课程目录下的“结课通知”。确认发出一次 `GET /api/courses/catalog/notices`，没有记录时显示“暂无结课通知”。
2. 完成一门课，等统计就绪，点击通知旁的刷新按钮。列表显示课程编号和按浏览器本地时区格式化的时间。撤销勾选不会删除历史通知。
3. 搜索其他课程。列表应保持不变，也不应重新请求通知。折叠后再展开才会重新读取快照。
4. 模拟慢速网络，展开后立即折叠。组件取消在途请求，旧响应不能覆盖下一次展开的结果。

## 区分空列表和失败

阻止通知请求后再展开，页面应提示读取失败，课程仍可操作。解除阻止并刷新通知即可恢复。双账号模式下，若服务返回 401，组件应通知上层结束会话，不能把登录过期显示成空列表。

## 练习

在 `flagship-project/course-manager-ui/src/starter/api.ts` 实现 `notices(signal)`，沿用会话凭据，禁用缓存并传递取消信号。保留接口返回的时间字符串，只在展示时转换时区。启用 `test/api.test.mjs` 的 `starter: implement notices`。

```bash
npm test --prefix flagship-project/course-manager-ui
npm run build --prefix flagship-project/course-manager-ui
```

下一步：[失败统计任务重试](./stats-retry.md)。
