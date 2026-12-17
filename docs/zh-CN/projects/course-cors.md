# 主项目实战：跨域会话与预检

同样是访问课程工作台，浏览器请求 `127.0.0.1:5173/api/session` 时由 Vite 转发，直接请求 `127.0.0.1:8080/api/session` 时则会跨域。两者主机相同，但端口不同。默认继续使用代理，本节在本机切换到直连模式。

## 固定两个端口

先按[登录与个人进度](./learner-sessions.md)构建后端，在同一个 Bash 终端设置并导出两个账号的密码。停止原服务，改用以下命令：

```bash
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar \
  --server.port=8080 --course.login.enabled=true --course.cors.ui-port=5173
```

另开终端，在仓库根目录执行：

```bash
cd flagship-project/course-manager-ui
npm ci
COURSE_API_DIRECT=true COURSE_API_PORT=8080 npm run dev -- --port 5173 --strictPort
```

打开 `http://127.0.0.1:5173`。不要改成 localhost。前端的 `COURSE_API_PORT` 指向后端，后端的 `course.cors.ui-port` 指向前端。若端口被占用，两端配置需要对应修改。构建静态文件时，直连地址在 `npm run build` 时写入，预览时不能再换目标地址。

## 看一次完整交互

在浏览器网络面板中按路径查找请求。确认目标端口为 8080，登录 alice，完成一节，刷新并退出。

| 请求 | 观察点 |
| --- | --- |
| GET /api/session | 返回当前会话和 CSRF 令牌，允许来源为前端的精确地址 |
| OPTIONS /api/login | 浏览器询问能否发送 POST 和自定义令牌头，预检不要求登录 |
| POST /api/login | 表单认证成功返回 204，工作台随后重新获取会话 |
| OPTIONS 和 PUT /api/courses/JAVA-BASICS/lessons/basics-variables/progress | 允许 PUT 和两个请求头后，实际写入仍须验证会话与令牌 |
| POST /api/logout | 退出后回到登录页 |

预检结果可能被浏览器缓存。直连请求通过 `credentials: 'include'` 携带会话，响应必须允许凭据。端口不同不等于 Cookie 隔离；不要在同一主机上同时运行多个同名会话应用做对照。

## 练习与反例

1. 在后端 starter 中补齐 `CourseCors.forPort`，只允许指定的本机来源。课程和会话查询只需 GET，登录、退出和 `/api/courses/*/stats/retry` 使用 POST，进度更新使用 PUT。按更具体的路径优先匹配，允许 `Content-Type` 和 `X-CSRF-TOKEN`。解除 `CourseCorsTest` 的禁用标记，运行 `mvn -B -pl flagship-project/course-manager-web/starter -am test`。
2. 前端 starter 的请求入口读取 `import.meta.env.COURSE_API_ORIGIN`，无直连地址时保留相对路径。不要从页面参数接收登录目标地址。
3. 只把前端端口改为 5174，后端仍允许 5173。浏览器不能读取会话；恢复 5173 后，错误密码返回 401，缺少令牌的写入返回 403。跨域许可不能替代身份验证。
4. 恢复默认模式时去掉后端跨域参数，前端不设置 `COURSE_API_DIRECT`，重新启动两端。此时网络面板显示的是前端端口。

下一步：[Redis 课程详情缓存](./course-detail-cache.md)。
