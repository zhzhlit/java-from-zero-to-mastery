# 主项目实战：异步结课通知

学习者反复勾选最后一节课，应该收到几条结课通知？本节约定每人每门课只有一条。通知记录的是后台首次确认结课的时间，当前是否学完仍以学习进度为准。

## 观察通知

按[异步学习统计](./progress-stats.md)启动单人模式的 solution，使用还没有结课通知的练习库。另开终端：

```bash
api=http://127.0.0.1:8080/api/courses
curl -fsS "$api/catalog/notices"
for id in basics-variables basics-methods; do
  curl -fsS -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' \
    "$api/JAVA-BASICS/lessons/$id/progress"
done
curl -fsS "$api/JAVA-BASICS/stats"
curl -fsS "$api/catalog/notices"
```

若统计仍是 `PENDING`，稍后重查最后两个接口。统计为 `READY` 且完成两节时，通知列表应包含一条 `courseCode` 为 `JAVA-BASICS` 的记录。记下 `notifiedAt`，撤销一节再重新完成，确认时间没有变化。双账号模式下身份来自会话，不能通过查询参数指定他人。

## 为什么不会重复

1. 进度写入用学习者和课程定位同一行，替换任务版本，保留通知时间。
2. 后台读取课节并重算统计。仅当课程非空、全部完成且通知时间为空时，才在更新统计的同一条 SQL 中写入时间。失败重试不会留下半条结果。
3. 更新要求版本匹配且任务仍在等待处理。若计算中途撤销勾选，旧任务更新零行，不能误发通知。

这里复用最新状态，不保留每次操作。后台读取前就撤销的结课、升级前已经处理完且没有新写入的记录，都不会自动补发。该方案只提供站内查询，不能保证外部邮件只发送一次。

## 练习

在 `flagship-project/course-manager-web/starter` 中完成 `ProgressStats.refreshPending` 和 `notices`。按通知时间倒序、课程编号升序查询本人记录。移除 `ProgressStatsTest` 的 `@Disabled`，检查重复消费、并发撤销和账号隔离。

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=ProgressStatsTest test
```

若没有通知，先核对账号和即时进度，再查统计状态。`FAILED` 表示已耗尽三次尝试；按日志中的版本号定位失败，修复后可直接[重试失败任务](./stats-retry.md)。

下一步：[工作台结课通知](./notices-ui.md)。
