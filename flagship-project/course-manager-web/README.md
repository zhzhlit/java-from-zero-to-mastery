# 主项目：Spring Boot 课程管理

`solution` 可运行；`starter` 已给出 HTTP 入口、JDBC 仓库和数据脚本，需补齐 `CourseService`、`CourseSearch` 和 `ProgressStats` 并移除对应测试上的 `@Disabled`。原 CLI 和它的学习记录不变。

[课程搜索压测基线](../../docs/zh-CN/projects/catalog-baseline.md)使用独立内存库。脚本和响应校验练习见 [benchmark](./benchmark/README.md)。[索引排序与性能对比](../../docs/zh-CN/projects/search-sort.md)介绍升序分页优化，starter 实现 `CourseSearch` 后启用 `CourseSearchTest`。

[课程原文检索与引用](../../docs/zh-CN/projects/lesson-retrieval.md)：`GET /api/courses/catalog/answers?q=数组下标` 查询随包发布的八篇入门讲义。starter 补齐 `LessonAnswers.answer` 后启用 `LessonAnswersTest`。

[课程检索评估](../../docs/zh-CN/projects/lesson-evaluation.md)：在测试目录补齐 `LessonEvaluation.score`，启用 `LessonEvaluationTest`，分别核对答案要点和引用。

[课程向量检索与拒答](../../docs/zh-CN/projects/lesson-vectors.md)：短语未命中时，用本地向量召回候选并验证词项覆盖。starter 完成 `LessonVectors` 并接入 `LessonAnswers` 后启用 `LessonVectorsTest`。

[基于讲义的本地模型讲解](../../docs/zh-CN/projects/lesson-rag.md)：双账号模式下 `POST /api/courses/catalog/explanations` 需要会话与 CSRF 令牌，模型默认关闭。starter 补齐 `LessonExplanation.generate` 后启用 `LessonExplanationTest`。

[学习助手复核记录与统计](../../docs/zh-CN/projects/assistant-review.md)：复用六道标准题，在测试目录的 `AssistantReview.summarize` 分别统计原文和模型讲解。starter 完成后启用 `AssistantReviewTest`。

根目录执行（Java 21）：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

服务默认监听 `127.0.0.1:8080`。8080 被占用时，可追加 `--server.port=18080` 并替换下列端口。H2 数据保存在启动目录的 `.course-manager/solution.mv.db`，同一目录重启会保留记录；starter 使用独立文件。停止服务用 Ctrl+C，勿同时打开同一 H2 文件。

可选[只读目录服务](../catalog-service/README.md)：追加 `--course.catalog.port=18081` 时公开详情改用远程快照，绕过本地详情缓存。默认端口 0 保留单体路径。

[目录调用超时、重试与降级](../../docs/zh-CN/projects/catalog-resilience.md)：远程等待预算 `--course.catalog.budget-ms=2000`，503 最多重试一次。`--course.catalog.fallback=true` 允许暂时不可用时返回本地详情，响应标记 `X-Catalog-Source: local-fallback`，默认关闭。

下列命令默认使用单人模式。双账号模式需设置两个密码并启用 `--course.login.enabled=true`，详见[登录与个人进度](../../docs/zh-CN/projects/learner-sessions.md)。该模式下读取进度需要登录，写入还需要 CSRF 令牌。

默认不开放跨域读取。可选 `--course.cors.ui-port=5173` 仅允许来自 `http://127.0.0.1:5173` 的工作台直连，详见[跨域会话与预检](../../docs/zh-CN/projects/course-cors.md)。starter 需实现 `CourseCors.forPort` 并启用 `CourseCorsTest`。

可选[Redis Streams 统计消费](../../docs/zh-CN/projects/stats-stream.md)使用独立的本机实例，启动参数 `--course.stats.stream-port=16390`。默认端口配置为 0，仍直接处理 H2 任务。starter 补齐 `StatsStream.run` 和 `ProgressStats.consume`。

可选[Redis 课程详情缓存](../../docs/zh-CN/projects/course-detail-cache.md)默认关闭。使用专用本机实例时添加 `--course.cache.enabled=true --course.cache.port=16389`，详情缓存 60 秒；个人进度不缓存。starter 需补齐 `CourseDetailCache.find` 并启用对应练习测试。

[缓存击穿保护](../../docs/zh-CN/projects/cache-singleflight.md)：启用缓存后，同一实例内同一课程的并发查询共享正在进行的加载。使用 `CourseDetailCacheTest` 验证失败传播与重试。

| 方法与路径 | 结果 |
| --- | --- |
| `GET /api/courses` | 课程列表 |
| `GET /api/courses/catalog/pages?page=1&size=10` | [分页查询](../../docs/zh-CN/projects/course-pagination.md)，每页最多 50 条，支持[关键词与编号排序](../../docs/zh-CN/projects/course-search.md) `q=java&order=DESC` |
| `GET /api/courses/{code}` | 课程和按学习顺序排列的课节 |
| `GET /api/courses/catalog/notices` | [异步结课通知](../../docs/zh-CN/projects/completion-notices.md)：当前学习者的课程编号与首次通知时间 |
| `GET /api/courses/{code}/stats` | [异步学习统计](../../docs/zh-CN/projects/progress-stats.md)：任务状态、失败次数、完成课节数与分钟数 |
| `POST /api/courses/{code}/stats/retry?revision={failedRevision}` | [失败统计任务重试](../../docs/zh-CN/projects/stats-retry.md)：携带会话和 CSRF 令牌，成功入队返回 202 |
| `GET /api/courses/{code}/progress` | 已完成课节、总数、完成百分比 |
| `PUT /api/courses/{code}/lessons/{lessonId}/progress` | 写入完成状态，返回 204；重复写入不增加记录 |

```bash
curl -fsS http://127.0.0.1:8080/api/courses/JAVA-BASICS
curl -fsS -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' \
  http://127.0.0.1:8080/api/courses/JAVA-BASICS/lessons/basics-variables/progress
curl -fsS http://127.0.0.1:8080/api/courses/JAVA-BASICS/progress
```

第一次完成一节后总数为 2，完成度为 50%；把请求体改为 `{"completed":false}` 可取消。不存在的课程、课节不在该课程下时返回 404，请求体无合法布尔值时返回 400。

详见 [中文实战课程](../../docs/zh-CN/projects/course-manager-web.md)。
