# 数据库扩展、收缩与应用回滚

[蓝绿发布](./18-blue-green-release.md) 可以把 HTTP 入口切回旧进程，但数据库由两个版本共享，切流不会撤销迁移、DDL 或已提交的写入。本章用 [PostgreSQL 练习模块](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/postgres) 现有的 Flyway 和 H2，在隔离内存库中执行新旧两套真实 JDBC 语句，不需要 Docker。

## 先扩展，再切应用，最后收缩

| 数据库阶段 | 变化 | 旧版 JDBC 读写 | 新版 JDBC 读写 |
| --- | --- | --- | --- |
| V1 | 创建课程表及 `legacy_track` | 可用 | 不可用：还没有 `summary` |
| V2：扩展 | 添加可空的 `summary`，保留 `legacy_track` | 可用，旧写入不要求提供摘要 | 可用，写入省略旧列，由旧列默认值兼容 |
| V3：收缩 | 删除 `legacy_track` | 读和插入失败：SQL 仍引用被删除的列 | 可用，已写入的摘要仍在 |

先把数据库迁到 V2，再让新版接流量。旧版仍能读取新版插入的行，也能写入新版可读的课程。在测试里让旧版只更新 `title`，不覆盖它不认识的 `summary`；重新启用新版后，摘要仍在，数据库版本仍是 V2。这是应用回滚，不是数据库回滚。

测试中的 `target("2")` 只限制向前迁移到 V2，不是把 V3 降回 V2 的命令。V3 是用于证明不兼容的独立步骤，不应和 V2 合在同一个生产发布窗口。参见 [Flyway target 配置](https://documentation.red-gate.com/fd/flyway-target-setting-277579044.html)。

## 什么时候可以删旧列

需要确认依赖旧列的应用实例、批任务和外部消费者都已退出，并且不再承诺回滚到依赖旧列的版本。否则即使旧实例的 HTTP 探针仍绿，实际读写也可能失败。发布前还要核对迁移的锁表影响、数据保留要求和备份恢复方案；复制旧结构不能找回已删除的数据。不要通过修改 Flyway 历史或跳过校验强行回滚。

## 运行练习

在仓库根目录执行：

```bash
mvn -B -pl exercises/cloud/postgres/solution -am test -Dtest=SchemaRolloutTest
```

三项测试分别验证：V1 数据和旧写入在 V2 仍可读；V2 回滚应用不丢新数据；V3 后旧查询和插入明确失败，新版继续可用。每项测试使用独立 H2 内存数据库，只显式加载 `db/schema-rollout` 测试目录，不运行 Compose 的迁移，也不连接外部数据库。

练习时，在 starter 的测试资源目录补上 V2，完成 `ExpandedCatalog`，再去掉 `SchemaRolloutTest` 上的 `@Disabled`。本章验证的是 H2 上的 SQL 契约，不证明 PostgreSQL 上的锁、耗时、许可或生产可回滚性，也未模拟两套完整应用实例。生产发布前应在目标数据库版本和接近实际数据量的环境复验。

下一步学习 [微服务与云原生综合复盘](./20-cloud-native-review.md)。
