# 报名冲突与有限重试

[上一课](./14-store-contract.md)里，两个学员同时报名，只有一个版本更新能成功。失败者拿到 CONFLICT 时，能确定的只有旧名单已经失效。是否还有名额，要重新读。

## 从头执行一次报名

假设 A 班有两个名额。alice 和 bob 都读到版本 0 的空名单，bob 先提交了版本 1。alice 若只修改旧快照的版本号再写，会把 bob 移除。正确做法是重新调用 enroll，从版本 1 的名单出发，把两个人一起保存到版本 2。

| 重读结果 | 返回值 | 是否再次写入 |
| --- | --- | --- |
| 已有 alice，即使已满 | ALREADY_ENROLLED | 否 |
| 没有 alice，名额已满 | FULL | 否 |
| 课程已不存在 | NOT_FOUND | 否 |
| 还有名额 | 根据条件写入返回 ENROLLED 或 CONFLICT | 是 |

## 限制请求成本

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/architecture)保留单次 enroll，新增可选入口：

```java
var result = enrollment.enrollWithRetry("A", "alice", 2);
```

这里的 2 包含首次尝试，最多读取两次、写入两次。传入 1 等同于单次报名，小于 1 须在访问存储前抛出 IllegalArgumentException。仅在返回 CONFLICT 且仍有预算时继续，否则立即返回最后一次结果。

数据库异常直接向上传递。例如提交后连接中断，客户端可能无法判断写入是否成功。这和条件更新明确返回零行不同。高竞争时立即重试还会增加数据库负担，因此由调用方选择较小的预算。

## 验证

完成 starter 的 enroll 和 enrollWithRetry，解除 EnrollmentRetryTest 禁用。测试用 RacingStore 在第一次写入前插入一次竞争提交，复现冲突而不依赖线程调度。

```bash
mvn -B -pl exercises/extensions/architecture/starter -Dtest=EnrollmentRetryTest test
mvn -B -pl exercises/extensions/architecture/solution -Dtest=EnrollmentRetryTest test
```

观察最终版本、名单以及读取和写入次数。把总次数从 2 改成 1 时，应直接返回 CONFLICT，名单里仍只有 bob。
