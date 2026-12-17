# 主项目实战：失败统计任务重试

学习进度已经提交，但后台连续三次读取失败。此时重新勾选课节会改动业务数据，刷新页面又只会读取结果。本节把恢复操作独立为一条命令，只重试刚才看到的失败任务。

## 先定位失败

读取 `GET /api/courses/JAVA-BASICS/stats`。只有 `FAILED` 响应包含 `failedRevision`。在后端日志中搜索这个 UUID，查看对应的 `Statistics refresh failed for revision` 和数据库异常。先排除故障，再重新排队。若状态一直是 `PENDING`，先确认调度已开启，检查批次积压，不要反复提交。

## 按版本重新排队

在[课程管理服务](./course-manager-web.md)单人模式下，若当前课程已有失败任务，可在同源页面的浏览器控制台运行：

```js
const path = '/api/courses/JAVA-BASICS/stats'
const stats = await fetch(path, { cache: 'no-store' }).then(r => r.json())
if (stats.state === 'FAILED' && stats.failedRevision) {
  const { csrf } = await fetch('/api/session').then(r => r.json())
  const response = await fetch(path + '/retry?revision=' + encodeURIComponent(stats.failedRevision), {
    method: 'POST', headers: { 'X-CSRF-TOKEN': csrf }
  })
  console.log(response.status)
}
```

单人模式也需要 CSRF 令牌。登录模式下，服务端从当前会话取账号，不接受调用方指定学习者。

| 响应 | 下一步 |
| --- | --- |
| 202 | 只表示已排队。稍后再读统计，确认是否变为 READY。 |
| 409 | 当前账号下没有匹配的失败版本。重读统计，不要盲目重放。 |
| 400 / 404 | 检查版本格式和课程编号。 |
| 401 / 403 | 检查会话和令牌，必要时重新登录。 |

## 复现实验

不需要破坏本地数据库。运行 solution 的测试，使用内存库和模拟故障验证两轮重试：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=ProgressStatsTest,LearnerSessionTest,CourseCorsTest test
```

阅读 `retryPreservesProgressAndNoticeAndDoesNotReplayAnOlderFailure`。第一轮重试后故障仍在，第二次失败必须拥有新的版本号。此时旧请求即使再次遇到 FAILED，也不能消耗新一轮重试机会。最终统计应恢复为一节、45 分钟，历史结课通知时间不变。

## starter 练习

在 Web starter 中实现 `ProgressStats.retry`。用一条 UPDATE 同时匹配学习者、课程、失败状态和版本，重置失败次数、生成新版本并转为 PENDING。用受影响行数判断是否成功，避免先查后改的竞争窗口。为 `CourseCors.forPort` 补充精确的 POST 路径，并启用上述三个练习测试。

下一步：[工作台统计重试](./retry-ui.md)。
