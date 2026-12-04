# Compose 与外部 PostgreSQL

## 本章目标

将[非 root 容器](./04-container-nonroot.md)中的单进程服务扩展为应用加数据库，理解启动依赖、运行时就绪状态和容器生命周期之外的数据生命周期。

新练习是 [compose-postgres-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/compose-postgres-basics)。先阅读模块 README，按 starter 补全查询，再对照 solution。默认 6 项测试使用 H2；真实数据库验证单独运行：

```bash
mvn -B -pl exercises/compose-postgres-basics/solution -am verify -Pcompose-it
```

需要运行中的 Linux Docker 引擎和 Compose；不会自动安装或启动 Docker。

## 网络与权限

应用容器通过内部服务名 db 连接 PostgreSQL。应用映射到宿主回环地址，数据库不开放宿主端口。容器中的 localhost 指容器本身，不能代替其他服务名。

管理用户 learning 负责建表及创建 course_reader；应用只授予后者 CONNECT、schema USAGE 和表 SELECT。GET /api/courses 按 id 返回课程，不提供写接口。密码在运行前通过环境变量注入，并通过 psql 的变量引用安全传入初始化 SQL。不要提交密码文件、输出插值后的 Compose 配置或把环境变量当作生产秘密管理系统。

参考 [psql 环境变量与变量语法](https://www.postgresql.org/docs/18/app-psql.html)。

## 启动顺序不是故障恢复

Compose 的 depends_on: service_healthy 等待数据库初始健康检查通过。pg_isready 检测是否接受连接，不会完整验证应用查询权限。

运行中数据库可能停止。此处数据库是课程查询的必需依赖，因此 readiness 同时包含 readinessState 和 db；失败时返回 503。liveness 只包含 livenessState，数据库不可用不应导致应用被反复重启。连接超时有界，数据库恢复后连接池重新连接，readiness 再次变为 UP。

真实测试停止并恢复数据库，分别检查两种探针，还验证 API 恢复。不要给所有外部依赖机械地加上相同健康策略。

参考 [Compose 启动顺序](https://docs.docker.com/compose/how-tos/startup-order/)。

## 容器可替换，数据需持久化

PostgreSQL 18 官方镜像采用版本化 PGDATA；本练习的命名卷挂载 /var/lib/postgresql。卷归属 Compose 项目，不设置固定容器名或全局卷名。真实测试插入数据后强制重建数据库容器，确认记录仍能被读取。

初始化 SQL 仅在空数据目录执行。重建容器不等于重新初始化，修改 SQL 或环境密码也不会修改已有库。down 默认保留卷，down --volumes 明确删除数据，不能用于修复用户已有数据库。

参考 [PostgreSQL 官方镜像的数据目录说明](https://hub.docker.com/_/postgres)及 [Compose 卷](https://docs.docker.com/reference/compose-file/volumes/)。

## 验证边界

默认 H2 测试覆盖排序、不可变结果、空列表、数据库约束、探针及敏感端点隐藏；后续迁移章节另有 6 项默认测试。compose-it 另外验证真实 JDBC 驱动、账号权限、故障恢复与卷持久化，以及后续章节的迁移行为。缺少 Docker 时默认构建仍可用，但不能据此声称真实数据库已验证；显式启用 profile 后环境不可用必须失败。

自动测试使用随机项目名和专用资源，清理仅作用于它们，不操作用户其他容器或执行全局 prune。手动运行及清理命令见模块 README。

## 复习与下一步

- 为什么 app 连接 db 而不是 localhost？
- 数据库停机时为什么 readiness 和 liveness 结果不同？
- 为什么只读 API 还应使用数据库只读账号？
- 为什么容器重建后初始化脚本不会重新执行？

下一步进入 [Flyway 与数据库版本迁移](./06-flyway-migrations.md)，处理已有数据库的 schema 演进。当前练习代码已包含后续章节的独立 migrate 服务，初始化脚本不再建课程表。
