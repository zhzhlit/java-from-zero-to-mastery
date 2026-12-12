# 蓝绿发布与回滚练习

复用 [健康检查模块](../health/README.md) 的可执行 JAR，在同一台机器模拟蓝、绿两个服务实例。Node 22 路由器只监听回环地址；不需要 Docker、集群或凭证。

## 练习

补全 `starter/release-router.mjs`，保留 `createReleaseRouter()` 返回的四个方法：

- `promote({ port, title })`：对指定回环端口做 readiness 和课程查询。两项都通过后才切换 `active`，并把旧实例记作 `previous`。
- `rollback()`：重新验证 `previous` 后切回；没有旧实例或旧实例不健康时拒绝操作。前后两项检查共享同一个超时预算。
- `status()`：报告当前和上一个成功通过检查的实例。候选检查期间仍然服务原实例；失败不能覆盖上一次可回滚目标。
- `handle(request, response)`：只转发 `GET /api/courses`。没有活动实例时返回 503；上游无效时返回 502，不隐式切换到其他版本。

将 starter 测试中的 `test.skip` 改为 `test` 后练习。参考实现可直接运行：

```bash
node --test exercises/cloud/deploy/solution/*.test.mjs
```

真实 JAR 启动、切流、业务检查失败和手工回滚步骤见 [中文课程](../../../docs/zh-CN/guide/08-microservices-cloud-native/18-blue-green-release.md)。这是本地的单进程模型，不是生产反向代理。
