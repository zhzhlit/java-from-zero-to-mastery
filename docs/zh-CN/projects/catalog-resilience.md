# 主项目实战：目录调用超时、重试与降级

[拆出只读目录](./catalog-service.md)以后，详情查询要经过网络。假设目录正在重启：马上返回 503、等待两秒没有正文、明确回答 404，这三种情况需要不同的处理。

## 一次请求只有一份等待预算

Web 在每次查询开始时用 `System.nanoTime()` 计算截止时间。默认 `course.catalog.budget-ms=2000`，取值 1 到 30000 毫秒。连接超时上限为 500 毫秒。第一次等待、50 毫秒退避和第二次等待共用同一份预算，不会因重试重新获得两秒。

例如第一次等了 1300 毫秒，退避后最多剩约 650 毫秒。只收到响应头不算完成：使用 JDK HTTP 客户端的 `sendAsync` 和 `BodyHandlers.ofByteArray()`，等待完整正文。超时取消当前任务；调用线程被中断时恢复中断标记并结束，不做降级。预算限制的是远程等待，不包括本地回退和后续 JSON 处理。

| 目录结果 | 再试一次 | 允许本地回退 |
| --- | --- | --- |
| 503 | 没有 Retry-After 且预算够退避时 | 仍不可用时允许 |
| 502、504、连接失败或等待超时 | 否 | 允许 |
| 404 | 否 | 否，保留 404 |
| 其他 HTTP 错误、JSON 解析失败、课程编号不匹配 | 否 | 否，返回 503 |

这里只重试读取详情的 GET，不能直接套用到写进度或重发任务上。收到 Retry-After 时不提前重试。详见[超时预算与受控重试](../guide/08-microservices-cloud-native/12-timeout-retry-budget.md)。

## 观察一次降级

按上一课构建两个应用并启动目录。用以下命令启动 Web，确保没有其他实例占用同一端口或 H2 文件：

```bash
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar --course.catalog.port=18081 --course.catalog.fallback=true
```

另开终端运行以下命令，停止目录后再执行一次：

```bash
curl -i http://127.0.0.1:8080/api/courses/JAVA-CORE
curl -i http://127.0.0.1:8080/api/courses/UNKNOWN
```

目录在线时分别返回 200 和 404。目录离线时，第一条走本地详情缓存与 H2，返回 200，并标记 `X-Catalog-Source: local-fallback` 和 `Cache-Control: no-store`；第二条本地也没有记录，仍返回 503，因为本地快照不能证明远程课程不存在。默认关闭降级时，两条离线请求都返回 503。

## 练习与验收

在 Web starter 的 `CatalogClient.find` 中实现上述策略。使用 `Result` 传递详情和降级标志，避免用共享字段记录上一次请求的结果。移除 `CatalogClientTest` 上的 `@Disabled`：

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=CatalogClientTest test
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=CatalogClientTest test
```

检查临时 HTTP 服务记录的调用次数：503 后恢复应为两次，带 Retry-After 的 503 只有一次。观察正文阻塞测试中锁存器的释放顺序，解释为什么它能识别只限制响应头等待的实现。

复盘：如果两个数据源的课节顺序已经不同，是否仍应允许本地降级？为什么即使降级成功，也不能用它决定用户是否有权修改进度？
