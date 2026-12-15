# 微服务与云原生综合复盘

本章把 [CI 门禁](./15-layered-ci-gates.md)、[失败证据](./16-ci-failure-evidence.md) 和 [蓝绿发布](./18-blue-green-release.md) 串成一次可重复的发布演练。[练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/review) 使用 Node 22 与本机 HTTP，不需要 Docker。

## 一次发布怎样判定

1. **先看 CI**：必需任务全部明确成功才检查候选。容器任务被跳过不代表成功。证据只保留任务状态，不复制日志、输出值或凭证。
2. **再查候选**：从现有旧版本出发，通过候选 readiness 和课程查询后才切到新版。没有旧版本时，本练习拒绝继续，因为没有可用的回滚路径。
3. **查稳定入口**：候选本身通过检查并不证明请求已路由正确。经同一个入口查询课程，核对预期课程标记，再判定发布。
4. **必要时回滚并验证**：切回前重新检查旧实例；切回后经稳定入口验证旧版业务。不要把“执行了回滚”当作“服务已恢复”。

| 证据结果 | 怎么读 |
| --- | --- |
| `gate-blocked` / `no-baseline` | 没有开始切流，先查 CI 或缺失的旧版本 |
| `invalid-topology` | 把后端端口误填为入口，或新旧标记相同，无法证明切流 |
| `promotion-rejected` | 候选不满足要求，稳定入口仍指向旧版 |
| `released` | 新版通过了稳定入口的业务验证 |
| `rolled-back` | 新版发布失败；旧版通过了回滚后的业务验证 |
| `rollback-failed` | 旧版没有通过回滚前检查，未切回 |
| `rollback-unverified` | 已切回，但稳定入口仍不满足业务验证，不能关闭故障 |

## 运行并查看证据

在仓库根目录执行：

```bash
node --test exercises/cloud/review/solution/*.test.mjs
```

其中一项让候选的直接查询先成功、切流后的实际请求再失败。测试会打印 `preflight: passed`、`smoke: failed`、`rollback: passed` 和 `rollbackSmoke: passed`。测试通过表示成功复现了故障与恢复，不是新版发布成功。另外两项分别让旧实例无法切回、以及切回后仍返回错误课程，确认不会把它们标为恢复完成。

回滚前还要检查数据库，而不是只重启旧实例。在同一仓库单独运行上一章的 Flyway/JDBC 用例：

```bash
mvn -B -pl exercises/cloud/postgres/solution -am test -Dtest=SchemaRolloutTest
```

观察为什么扩展 (V2) 后可以切回旧应用，而删除旧列 (V3) 后旧查询和写入失败。应用回滚不回退数据库，H2 结果也不代表目标 PostgreSQL 或生产环境已验证。

## 边界与下一步

网关和接口请求是真实的本机 HTTP；后端故障、CI `needs` 和发布标记由测试构造。这里没有从 GitHub 读取授权结果，也不发布真实服务。演练串行操作一个路由器，生产还需要把 CI 证据与同一制品版本绑定，控制并发发布以及记录审计；回滚期间还需保留数据兼容性和操作窗口。复盘时，结合此前的指标、追踪和门禁证据判断问题发生在哪一层，不把所有错误都归为“部署失败”。

完成这一阶段后，进入 [Spring Boot 课程管理实战](../../projects/course-manager-web.md)，把已有命令行课程管理演进为单体服务。
