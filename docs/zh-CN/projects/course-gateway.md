# 主项目实战：网关路由与统一入口

上一课把[超时、重试和降级](./catalog-resilience.md)放在 Web 的目录客户端。本课新增一个独立的 Java 网关。客户端只记一个端口，网关按方法和路径选择上游，不替 Web 决定用户身份或重试业务请求。

## 路由表

| 网关入口（127.0.0.1:18080） | 上游与行为 |
| --- | --- |
| GET /api/catalog/courses/{code} | 目录 18081，去掉 /api 前缀，只读公开快照 |
| GET /api/courses、/api/courses/{code} | Web 8080，保留原详情缓存或远程降级策略 |
| GET /api/courses/catalog/pages、/api/courses/catalog/notices | Web，保留分页查询参数，通知仍按会话隔离 |
| GET /api/courses/catalog/answers | Web，保留课程检索参数 q |
| GET /api/session，POST /api/login、/api/logout | Web，保留表单、会话 Cookie 和 CSRF 令牌 |
| GET /api/courses/{code}/progress、/api/courses/{code}/stats | Web，查询个人学习进度和统计 |
| PUT /api/courses/{code}/lessons/{id}/progress | Web，原样传递 JSON |
| POST /api/courses/{code}/stats/retry | Web，保留 revision，原样返回 202 或 409 |

工作台仍走 Web 路径。公开目录入口用于比较两条调用链，不传 Cookie、CSRF 或任意查询参数，也不接收目录下发的 Set-Cookie。上游主机默认是本机，主机与端口只在启动时配置。路由先匹配原始路径，再构造目标地址，不接受任意代理目标。

## 启动和故障演练

按照[网关运行说明](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/flagship-project/course-gateway)构建并分别启动目录、Web 和网关。在另一个终端执行：

```bash
curl -i http://127.0.0.1:18080/api/catalog/courses/JAVA-CORE
curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE
curl -i 'http://127.0.0.1:18080/api/courses/catalog/pages?page=1&size=2'
```

两条详情请求都应返回 200。只停止目录，再次执行。直达目录的请求因无法连接返回 502；Web 详情在关闭降级时返回 503；分页继续返回 200。重启目录即可恢复。网关最多等待上游完整响应 4 秒，超时返回 504。不要把每层的重试次数相乘。

需要连接工作台时，在已安装前端依赖的仓库根目录执行：

```bash
COURSE_API_PORT=18080 npm run dev --prefix flagship-project/course-manager-ui
```

使用默认的同源开发代理，不开启直连。按[登录与个人进度](./learner-sessions.md)启用双账号后，应能登录、完成课节、刷新并退出。网关不存储会话，登录后以 Web 返回的新 Cookie 和新 CSRF 令牌为准。

## 排查：为什么目录停服却返回 401

在双账号模式下退出登录，停止目录，分别请求 Web 公开详情和个人进度。前者应为 503，后者应为 401。先绕过网关直连 Web，确认是代理改写了状态，还是 Web 本身就返回了错误状态。

Spring MVC 处理 `ResponseStatusException` 时可能触发容器内部的 ERROR 分派。如果此时重新要求登录，原始 503 就会变成 401。Web 的 `SessionConfig` 只放行 `DispatcherType.ERROR`，不公开 `/error` 路径。匿名用户直接请求该路径仍应得到 401。

在真实随机端口上运行回归测试，检查上述三个状态。Web starter 可移除同名测试的 `@Disabled` 后复验。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=CatalogErrorDispatchTest test
```

## 练习与验收

在 `flagship-project/course-gateway/starter` 完成 `Route.match`、`requestHeaders` 和 `responseHeaders`。只允许表内方法和路径。Web 请求只传 Content-Type、Cookie、X-CSRF-TOKEN；两个上游响应均保留 Content-Type、Cache-Control，仅 Web 额外保留 Set-Cookie 和 X-Catalog-Source。移除 `GatewayTest` 的 `@Disabled` 后运行：

```bash
mvn -B -pl flagship-project/course-gateway/starter -am test
mvn -B -pl flagship-project/course-gateway/solution -am test
```

测试启动两个临时 HTTP 上游，验证路径改写、请求头隔离、编码、冲突响应和停服行为。非白名单路由返回 404，超过 16 KiB 的请求体返回 413。

## 复盘

为什么公开目录不应获得会话？如果在网关自动重试进度写入，会怎样影响失败诊断？这个示例在内存中接收完整上游响应，默认信任本机的两个服务，适合小型 JSON 课程接口，不提供生产环境的流量控制或大文件代理。
