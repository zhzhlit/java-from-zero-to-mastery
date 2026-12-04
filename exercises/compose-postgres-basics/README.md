# Compose 与 PostgreSQL 练习

本模块承接非 root 容器课程，新增独立的只读课程 API。Java 21、Spring Boot 和 JDBC 沿用项目版本；PostgreSQL JDBC 驱动由现有 Boot BOM 管理。

## 练习目标

- starter：补全 CourseRepository.findAll，按 id 排序并返回不可变快照，移除两个测试类的 @Disabled。
- solution：提供完整查询、隔离内存库测试及真实 Compose 集成测试。
- 基础设施文件已经提供，不需要重复实现上一章的打包与容器限制。

默认测试使用 H2，仅验证映射、约束与 HTTP 契约，不能作为 PostgreSQL 兼容性证明。

```bash
mvn -B -pl exercises/compose-postgres-basics/starter,exercises/compose-postgres-basics/solution -am clean verify
mvn -B -pl exercises/compose-postgres-basics/solution -am verify -Pcompose-it
```

第二条要求 Docker CLI、Compose 和运行中的 Linux 引擎。它会构建镜像，使用随机项目名、端口、密码和独立命名卷，验证 3 项真实场景：非 root/数据库只读账号、数据库停机时 readiness 503 但 liveness 200、数据库容器重建后数据仍在。结束只清理本次项目的容器、网络、卷和本地镜像标签；失败输出保留在测试临时目录。不执行全局 prune。引擎不可用时该 profile 直接失败，不会伪装为跳过成功。

## 手动运行

在仓库根目录先完成 package，再进入 solution。密码通过环境变量传递，不写入代码、镜像或命令参数。示例生成随机练习密码；环境变量仍可被 Docker 管理员查看，不是生产秘密管理方案。

```bash
mvn -B -pl exercises/compose-postgres-basics/solution -am package
cd exercises/compose-postgres-basics/solution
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

应用仅通过内部 DNS 名 db 访问数据库；数据库不发布宿主端口，API 仅绑定宿主 127.0.0.1。应用使用 course_reader 的 SELECT 权限，管理账号 learning 只用于初始化和练习维护。数据库卷挂载 PostgreSQL 18 的 /var/lib/postgresql；不要照搬旧版本的 data 路径。

depends_on 的 service_healthy 只控制首次启动顺序，pg_isready 仅说明服务接受连接，不证明应用账号可用。真正的 readiness 由应用连接池执行数据库检查；数据库故障不进入 liveness，恢复后由连接池重新建立连接。此例数据库是读取课程的必需依赖，其他系统需按业务判断 readiness 依赖。

初始化脚本仅对空数据目录执行，不能用于已有库的版本迁移。下一阶段学习数据库迁移；本模块不承诺生产部署、HA、备份、认证 API 或秘密轮换。

课程见 [Compose 与外部 PostgreSQL](../../docs/zh-CN/guide/08-microservices-cloud-native/05-compose-postgres.md)。
