# 主项目实战：Vue 课程工作台

本章在 [Spring Boot 课程管理](./course-manager-web.md) 上增加 Vue 3 与 TypeScript 前端。左侧选择课程，右侧查看课节和完成度。手机宽度下课程选择移到顶部。课程与进度均来自后端，页面不另存一份进度。

## 启动

按上一章运行 solution JAR。另开终端，从仓库根目录执行：

```bash
cd flagship-project/course-manager-ui
npm ci
npm run dev
```

使用 Node 22.12 以上的 22.x。打开终端给出的地址，默认是 http://127.0.0.1:5173 。后端默认监听 8080。使用其他端口时，例如 18090，执行 `COURSE_API_PORT=18090 npm run dev`。前端向同源的 `/api/courses` 发请求，[Vite 代理](https://vite.dev/config/server-options.html#server-proxy)转发给本机 Spring Boot。浏览器不直接跨域访问 8080；这不是生产 CORS 或身份认证配置。

## 从一次点击看接口契约

| 操作 | 请求 | 页面依据 |
| --- | --- | --- |
| 进入工作台 | GET /api/courses/catalog/pages?page=1&size=10 | items 中的课程编号、名称、阶段及分页信息 |
| 切换课程 | GET /api/courses/{code} | 服务端排序的课节、时长 |
| 读取进度 | GET /api/courses/{code}/progress | completedLessonIds、totalLessons、completionPercent |
| 标记或取消 | PUT /api/courses/{code}/lessons/{lessonId}/progress | 请求体为 `{"completed":true}` 或 `{"completed":false}`，成功返回 204 |

204 没有 JSON 响应体。写入成功后重新读取进度，不在浏览器里自行加减百分比。请求超时时，服务器可能已保存变更；先刷新确认，再决定是否重试。切换课程时取消旧的读取，避免先发后到的响应覆盖新课程。地址中的 `#/courses/JAVA-CORE` 可直接刷新，也可用浏览器后退和前进切换。

## 动手与验收

运行 `npm run dev:starter`，按 `src/contracts.ts` 补全 `src/starter/api.ts`。注意路径编码、GET 请求取消、非成功状态和空响应体。参考 [工作台源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/flagship-project/course-manager-ui)。完成后在前端目录执行 `npm run build` 和 `npm run preview`；类型检查覆盖两套实现，预览使用 solution。

1. 从空进度开始，打开 Java 基础回顾，完成第一节，确认进度变成 50%。
2. 切换到 Java 核心综合复盘，确认有三节且未继承基础课的完成状态。后退并刷新，基础课仍为 50%。
3. 取消第一节，确认进度恢复到 0%。停止后端再刷新，应看到失败状态；恢复服务并重试。
4. 查看窄屏布局，确认课节名称和操作按钮均可见。

下一步：[课程分页查询](./course-pagination.md)。
