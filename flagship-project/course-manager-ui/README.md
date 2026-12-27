# 课程工作台

使用 Java 21、Maven 和 Node 22.12+（22.x）。在仓库根目录开两个终端。

终端一启动 [Spring Boot API](../course-manager-web/README.md)：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

终端二启动 Vue 应用：

```bash
cd flagship-project/course-manager-ui
npm ci
npm run dev
```

访问终端显示的本机地址（默认 http://127.0.0.1:5173）。如果后端启动时指定了 `--server.port=18090`，请在启动前端的终端先执行 `export COURSE_API_PORT=18090`。开发和预览默认只代理课程和会话 API。设置 `COURSE_API_DIRECT=true` 可在开发或构建时切换到本机直连，需同步配置后端允许的前端端口，见[跨域会话与预检](../../docs/zh-CN/projects/course-cors.md)。

- 练习：`npm run dev:starter`，补全 `src/starter/api.ts` 的接口方法。未完成时会进入加载失败状态。
- 参考实现：`src/solution/api.ts`。两种模式共用组件、类型与同一后端数据。
- 请求契约测试：`npm test`。补完 starter 后在 `test/api.test.mjs` 移除对应的 `test.skip`。
- 检查构建：`npm run build`（含类型检查），再用 `npm run preview` 预览 solution。构建文件位于 `dist/`；直接打开 HTML 不会获得 API 代理。

[第 106 课：工作台学习助手](../../docs/zh-CN/projects/lesson-assistant.md)从课程详情打开，支持检索入门讲义、取消请求和跳转原文。starter 需实现 `answer` 并启用对应测试。

[第 110 课：工作台讲解与原文核对](../../docs/zh-CN/projects/assistant-explanations.md)在登录后按需生成讲解。starter 需实现 `explain` 并启用对应契约测试。

统计失败时，使用[工作台统计重试](../../docs/zh-CN/projects/retry-ui.md)重新排队。starter 需实现 `retryStats` 并启用对应契约测试。

展开课程目录下的[结课通知](../../docs/zh-CN/projects/notices-ui.md)读取个人记录。starter 需实现 `notices` 并启用对应契约测试。

[课程搜索与排序](../../docs/zh-CN/projects/course-search.md) 支持按编号和标题检索，清空筛选不影响详情。[工作台统计刷新](../../docs/zh-CN/projects/stats-ui.md) 介绍时长统计的限次轮询和失败恢复。用例和故障验收见[中文课程](../../docs/zh-CN/projects/course-manager-ui.md)。[课程分页查询](../../docs/zh-CN/projects/course-pagination.md) 介绍加载更多和失败重试。默认单人运行，可切换到[双账号登录](../../docs/zh-CN/projects/learner-sessions.md)，勿将开发服务器暴露到公网。
