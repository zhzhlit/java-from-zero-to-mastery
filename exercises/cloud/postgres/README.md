# Compose 与 PostgreSQL 练习

本模块承接非 root 容器课程，提供只读课程 API、Compose 和 Flyway 迁移。Java 21、Spring Boot 和 JDBC 沿用项目版本；PostgreSQL JDBC 驱动由现有 Boot BOM 管理。Flyway core 与 PostgreSQL 插件在本模块固定为 11.20.3，用于已有 PostgreSQL 18 镜像；不升级其他模块或 Boot。

## 练习目标

- starter：补全 CourseRepository.findAll 和 V2 迁移，为 level 添加 BEGINNER 默认值、非空约束，以及 BEGINNER/INTERMEDIATE/ADVANCED 值约束，移除三个测试类的 @Disabled。
- solution：提供完整查询、隔离内存库与迁移测试，以及真实 Compose/PostgreSQL 集成测试。
- V1、迁移服务和容器限制已经提供；不要修改已经执行过的 V1 来实现新增字段。

默认 12 项测试使用 H2，验证映射、约束、HTTP 契约和迁移规则，不能作为 PostgreSQL 兼容性证明。

```bash
mvn -B -pl exercises/cloud/postgres/starter,exercises/cloud/postgres/solution -am clean verify
mvn -B -pl exercises/cloud/postgres/solution -am verify -Pcompose-it
```

第二条要求 Docker CLI、Compose 和运行中的 Linux 引擎。6 项真实测试使用随机项目名、端口、密码和独立命名卷，验证只读账号与非 root、故障恢复、持久化、带数据升级及重复迁移、显式 baseline、checksum 校验失败。结束只清理本次项目的容器、网络、卷和本地镜像标签；失败输出保留在测试临时目录。不执行全局 prune。引擎不可用时该 profile 直接失败，不会伪装为跳过成功。

## 手动运行

在仓库根目录先完成 package，再进入 solution。密码通过环境变量传递，不写入代码、镜像或命令参数。示例生成随机练习密码；环境变量仍可被 Docker 管理员查看，不是生产秘密管理方案。

```bash
mvn -B -pl exercises/cloud/postgres/solution -am package
cd exercises/cloud/postgres/solution
export POSTGRES_PASSWORD="$(openssl rand -hex 24)"
export LEARNING_DB_PASSWORD="$(openssl rand -hex 24)"
docker compose --project-name java-mastery-pg config --quiet
docker compose --project-name java-mastery-pg up --build --detach --wait
curl http://127.0.0.1:18080/api/courses
curl http://127.0.0.1:18080/actuator/health/readiness
docker compose --project-name java-mastery-pg stop db
curl -i http://127.0.0.1:18080/actuator/health/readiness
curl -i http://127.0.0.1:18080/actuator/health/liveness
docker compose --project-name java-mastery-pg start db
docker compose --project-name java-mastery-pg down
```

down 保留练习卷。仅在确认不再需要该项目数据时，显式运行 `docker compose --project-name java-mastery-pg down --volumes --rmi local` 删除本练习数据。不要对其他项目操作。

重用已有卷必须继续使用初始化时的密码，不要重新生成；修改环境变量不会改变数据库中已存在账号的密码。忘记密码时先按数据库管理方式恢复，不要靠删除已有数据解决。

## 边界

应用仅通过内部 DNS 名 db 访问数据库；数据库不发布宿主端口，API 仅绑定宿主 127.0.0.1。应用使用 course_reader 的 SELECT 权限且关闭自动迁移；一次性 migrate 服务使用 learning 管理账号，成功退出后 app 才启动。管理密码不会传给 app。数据库卷挂载 PostgreSQL 18 的 /var/lib/postgresql；不要照搬旧版本的 data 路径。

depends_on 的 service_healthy 只控制首次启动顺序，pg_isready 仅说明服务接受连接，不证明应用账号可用。真正的 readiness 由应用连接池执行数据库检查；数据库故障不进入 liveness，恢复后由连接池重新建立连接。此例数据库是读取课程的必需依赖，其他系统需按业务判断 readiness 依赖。

初始化脚本仅对空数据目录创建账号和 schema 使用权限；表结构由 Flyway V1/V2 管理，V1 只授予 course_reader 课程表的 SELECT，不授予迁移历史表或未来其他表的读取权限。baseline-on-migrate 默认关闭，clean 禁用；非空且无历史表的旧库会使迁移失败并阻止 app 首次启动。不得用删卷、repair 或修改历史表掩盖失败。

## 从 v0.8.4 旧卷升级

先备份、停止本项目 app，保留旧密码，并核对 course 表与 V1 完全相符：id BIGINT 主键、title VARCHAR(200) NOT NULL，无 level 列。baseline 不验证结构，不确定时不要执行以下命令。不要对其他项目或生产库直接套用。

```bash
docker compose --project-name java-mastery-pg stop app
docker compose --project-name java-mastery-pg build
docker compose --project-name java-mastery-pg up --detach --wait db
docker compose --project-name java-mastery-pg exec -T db pg_dump -U learning -d learning -Fc --file=/tmp/before-flyway.dump
docker compose --project-name java-mastery-pg cp db:/tmp/before-flyway.dump ./before-flyway.dump
docker compose --project-name java-mastery-pg run --rm migrate --spring.main.web-application-type=none --spring.flyway.enabled=true --spring.flyway.baseline-on-migrate=true --spring.flyway.baseline-version=1
docker compose --project-name java-mastery-pg up --detach --wait
```

备份文件含业务数据，不要加入 Git。该 opt-in 只用于已核对的旧卷，不要写回默认配置。旧卷已有的 course_reader 表权限继续保留；今后新增表需明确审查并授予所需权限。迁移失败时 app 不应继续上线，先检查日志和实际结构；已运行的旧 app 不会被 depends_on 自动关闭，因此升级前必须主动停 app。

本模块不承诺生产部署、HA、自动备份恢复、认证 API 或秘密轮换。

## 数据库扩展与收缩练习

这一节只使用 `src/test/resources/db/schema-rollout` 中的独立迁移和临时 H2 数据库，不改应用启动使用的 `db/migration` 或 Compose 数据卷。

在 starter 中新增 `V2__add_course_summary.sql`，给 `release_course` 添加可空的 `summary VARCHAR(160)`，保留旧字段和默认值。实现 `ExpandedCatalog` 的插入和查询，只使用新版需要的列；完成后移除 `SchemaRolloutTest` 的 `@Disabled`，把下面命令的 solution 改为 starter。

```bash
mvn -B -pl exercises/cloud/postgres/solution -am test -Dtest=SchemaRolloutTest
```

预期 V2 保留新旧读写，回滚应用时摘要不丢失；V3 删除旧字段后，旧查询和插入明确失败。详见 [数据库扩展、收缩与应用回滚](../../../docs/zh-CN/guide/08-microservices-cloud-native/19-schema-rollout.md)。

课程见 [Compose 与外部 PostgreSQL](../../../docs/zh-CN/guide/08-microservices-cloud-native/05-compose-postgres.md)。
后续见 [Flyway 与数据库版本迁移](../../../docs/zh-CN/guide/08-microservices-cloud-native/06-flyway-migrations.md)。
