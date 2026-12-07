# Flyway 与数据库版本迁移

## 本章目标

承接 [Compose 与外部 PostgreSQL](./05-compose-postgres.md)，在同一个练习中区分空库初始化与已有数据升级。Compose 的 PostgreSQL 初始化目录只在空数据目录执行，不会管理后续版本。

练习见 [compose-postgres-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/compose-postgres-basics)。starter 保留 V1 及基础设施，补全 V2 的字段与约束，再启用 CourseMigrationTest 和 ComposePostgresIT；仍需完成上一章的 CourseRepository。

## 迁移按版本追加

V1__create_courses.sql 创建课程并插入示例数据；V2__add_course_level.sql 给现有表增加 level，默认 BEGINNER，且仅允许 BEGINNER、INTERMEDIATE、ADVANCED。旧行获得默认值，id 和 title 不变。读取 API 保持原契约。

已经执行过的版本迁移不能直接修改。Flyway 保存版本、checksum 和执行结果；历史表还可能包含 schema 创建、baseline 等记录，不要把总行数误当成版本 SQL 数量。新增变更应追加新版本，而不是删除历史记录、repair 校验和或删除数据库重跑。

参考 [Flyway 迁移说明](https://documentation.red-gate.com/flyway/flyway-concepts/migrations)。

## 独立迁移服务

Compose 顺序是 db 健康、migrate 成功退出、app 启动：

- db 初始化脚本只创建账号及 schema 使用权限，不再负责创建课程表。V1 单独授予课程表 SELECT，不授权迁移历史表或未来其他表。
- migrate 使用同一应用镜像，以非 Web 模式开启 Flyway，使用管理账号；任务完成后退出。
- app 关闭自动迁移，只使用 course_reader，不接收管理密码。数据库仍不发布宿主端口。

两个 Flyway 依赖在本模块固定为 11.20.3；PostgreSQL 支持需要独立的 database-postgresql 插件。项目没有全局升级 Boot 或改变其他模块依赖。参考 [Flyway PostgreSQL 支持](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database)。

depends_on 的 service_completed_successfully 控制首次启动依赖，不会自动关闭已经在运行的旧 app。升级前应主动停旧应用，完成备份、迁移后再启动。生产还需考虑滚动发布与新旧版本兼容，本章不声称已解决这些问题。

## 旧库不能自动认领

baseline-on-migrate 默认关闭，clean 禁用。发现非空库但没有 Flyway 历史时，默认失败，不推测该库等价于 V1。

升级 v0.8.4 的练习卷时，先备份并核对真实结构，再显式 baseline 到 1，仅执行 V2。baseline 本身不验证表是否正确。完整命令见模块 README，包含 pg_dump 和一次性 opt-in；不能把 baseline-on-migrate=true 留在默认配置，也不能通过删卷绕过问题。

校验失败应阻止新应用启动。先核对脚本、目标库及历史，而不是自动 repair。迁移成功不等于完成了备份恢复演练或可安全回滚。

## 验证

```bash
mvn -B -pl exercises/compose-postgres-basics/starter,exercises/compose-postgres-basics/solution -am clean verify
mvn -B -pl exercises/compose-postgres-basics/solution -am verify -Pcompose-it
```

默认新增 6 项迁移测试：空库升级、带数据升级、重复执行、修改历史脚本后的校验失败、显式 baseline、禁用 clean。使用隔离的 H2 数据库，不能代替真实 PostgreSQL 验证。

真实 profile 在独立 Compose 项目中验证 PostgreSQL 18：保留数据升级、幂等执行、拒绝非法 level、无历史表的旧库先失败后显式 baseline，以及模拟 checksum 不一致时迁移进程非零退出。测试对历史表的故障注入仅限自己的临时 schema，业务代码不提供修改历史表的能力。

原有只读账号、非 root、探针恢复与命名卷持久化测试继续运行。结束只清理测试项目，不执行全局 prune。

## 复习与下一步

- 为什么新增字段应放在 V2，而不是修改 V1？
- baseline 为什么不能替代结构核对？
- 运行时应用为什么不需要迁移账号的密码？
- 为什么通过所有测试也不能证明生产迁移可回滚？

下一步进入[构建镜像与归档交付](./07-image-delivery.md)，验证已构建产物在独立环境中的运行。
