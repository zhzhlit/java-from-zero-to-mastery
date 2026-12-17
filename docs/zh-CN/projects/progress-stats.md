# 主项目实战：异步学习统计

完成一节课时，工作台需要立即知道勾选是否成功，但已完成课节的总时长可以稍后重算。本节用 H2 任务表和 Spring 定时任务实现这一分工，无需额外消息服务。统计的是课节标注的分钟数，不是实际在线时长。

## 观察一次异步刷新

在仓库根目录启动 solution，使用单人模式：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

另开终端。以下例子假设 Java 基础课程最初没有已完成课节：

```bash
course=http://127.0.0.1:8080/api/courses/JAVA-BASICS
curl -fsS -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' \
  "$course/lessons/basics-variables/progress"
curl -fsS "$course/progress"
curl -fsS "$course/stats"
```

写入成功返回 204，进度立即为 50%。统计可能仍是 PENDING，也可能已完成。稍后重新请求 `GET /api/courses/JAVA-BASICS/stats`：

```json
{"state":"READY","attempts":0,"completedCount":1,"completedMinutes":45}
```

反复完成同一节，分钟数仍为 45。取消后重算为 0。启用[双账号登录](./learner-sessions.md)后，接口只返回会话所属账号的数据，匿名访问返回 401。

## 为什么不会重复累加

1. `CourseRepository.setCompletion` 在同一事务中登记任务并更新进度。任一步失败都会回滚。每个账号和课程只保留一行，单人模式使用空字符串标识，新的提交替换旧版本。
2. 调度器默认每轮结束后等待 2000 毫秒，每批最多取 50 条 PENDING。任务从当前完成记录重新计算，不按调用次数累加。
3. 写回时同时检查账号、课程、版本和状态。若读取期间又有新提交，旧任务更新零行，新版本留到下一轮处理。
4. 单项数据库处理失败时记录版本和异常，增加失败次数 `attempts`。连续失败三次后状态为 FAILED，停止自动重试。修复原因后可按[失败版本重试](./stats-retry.md)，无需改动学习进度。PENDING 和 FAILED 的统计值为 null，不能当作零。

## 恢复与练习

给启动命令追加 `--course.stats.enabled=false`，提交一次进度，确认统计保持 PENDING。停止服务，在相同目录去掉参数重新启动，原 H2 文件中的任务会继续处理。升级前已有完成记录且没有统计行的账号，也会在启动时补建任务。可用 `--course.stats.delay-ms=5000` 放慢调度，方便观察。

starter 默认关闭调度。补齐 `ProgressStats.refreshPending`，启用 `ProgressStatsTest` 并运行以下命令。测试直接驱动处理器，无需定时等待。完成后用 `--course.stats.enabled=true` 启动 starter。

```bash
mvn -B -pl flagship-project/course-manager-web/starter -am test
```

这里的任务表合并了中间状态，适用于只关心最新结果的统计。若每次变更都要通知学习者，就需要单独保存事件，不能复用这张表覆盖历史。

下一步：[工作台统计刷新](./stats-ui.md)。
