# Java 从入门到精通

一套面向大学生、Java 初级开发者和中级开发者的开源学习项目，以 Java 21 为基线，提供系统课程、工程手册和递进式实战。

> 当前学习版本：v0.9.2。课程已覆盖 Java 基础、企业开发、中间件、Java 高级及云原生综合复盘；主项目提供 Spring Boot 课程管理 API 和 Vue 学习工作台。

## 三条学习主线

- **系统课程**：按照明确路线从开发环境、Java 基础逐步走向企业开发、JVM、分布式和云原生。
- **精选手册**：面向日常开发快速查阅 API、实践边界和排查方法。
- **实战项目**：使用独立小项目训练单项能力，并通过“在线学习与知识社区”持续演进综合工程能力。

## 技术基线

- Java 21 LTS
- Maven 3.9+
- JUnit 5
- Spring Boot 3
- VitePress 1.6
- GitHub Actions 与 GitHub Pages

## 快速开始

验证全部 Java 示例和练习：

```bash
mvn -B verify
```

运行第一个示例：

```bash
mvn -B -pl examples/first-java-program -am clean test
java -cp examples/first-java-program/target/classes io.github.javamastery.examples.HelloJava
```

验证 Java 基础示例与练习：

```bash
mvn -B -pl examples/java-basics -am test
mvn -B -pl exercises/basics/language/starter -am compile
mvn -B -pl exercises/basics/language/solution -am test
```

验证 Java 核心示例与面向对象练习：

```bash
mvn -B -pl examples/java-core -am test
mvn -B -pl exercises/basics/oop/starter -am compile
mvn -B -pl exercises/basics/oop/solution -am test
```

验证 JUnit 5 专项练习：

```bash
mvn -B -pl exercises/foundation/testing/starter -am test
mvn -B -pl exercises/foundation/testing/solution -am test
```

验证数据结构基础练习：

```bash
mvn -B -pl exercises/foundation/structures/starter -am test
mvn -B -pl exercises/foundation/structures/solution -am test
```

验证算法入门练习：

```bash
mvn -B -pl exercises/foundation/algorithms/starter -am test
mvn -B -pl exercises/foundation/algorithms/solution -am test
```

验证网络基础练习：

```bash
mvn -B -pl exercises/foundation/network/starter -am test
mvn -B -pl exercises/foundation/network/solution -am test
```

验证操作系统基础练习：

```bash
mvn -B -pl exercises/foundation/os/starter -am test
mvn -B -pl exercises/foundation/os/solution -am test
```

验证数据库基础练习：

```bash
mvn -B -pl exercises/web/database/starter -am test
mvn -B -pl exercises/web/database/solution -am test
```

验证 JDBC 基础练习：

```bash
mvn -B -pl exercises/web/jdbc/starter -am test
mvn -B -pl exercises/web/jdbc/solution -am test
```

验证 HTTP 基础练习：

```bash
mvn -B -pl exercises/web/http/starter -am test
mvn -B -pl exercises/web/http/solution -am test
```

验证 Servlet 基础练习：

```bash
mvn -B -pl exercises/web/servlet/starter -am test
mvn -B -pl exercises/web/servlet/solution -am test
```

验证 Web 基础综合练习：

```bash
mvn -B -pl exercises/web/review/starter -am test
mvn -B -pl exercises/web/review/solution -am test
```

验证 Spring Boot 基础练习：

```bash
mvn -B -pl exercises/spring/boot/starter -am test
mvn -B -pl exercises/spring/boot/solution -am test
```

验证 Spring Boot 配置练习：

```bash
mvn -B -pl exercises/spring/config/starter -am test
mvn -B -pl exercises/spring/config/solution -am test
```

验证 Spring Boot REST 校验练习：

```bash
mvn -B -pl exercises/spring/validation/starter -am test
mvn -B -pl exercises/spring/validation/solution -am test
```

验证 Spring Boot 分层架构练习：

```bash
mvn -B -pl exercises/spring/layers/starter -am test
mvn -B -pl exercises/spring/layers/solution -am test
```

验证 Spring Boot JDBC 与事务练习：

```bash
mvn -B -pl exercises/spring/transactions/starter -am test
mvn -B -pl exercises/spring/transactions/solution -am test
```

验证 Spring Boot 日志与请求追踪练习：

```bash
mvn -B -pl exercises/spring/logging/starter -am test
mvn -B -pl exercises/spring/logging/solution -am test
```

验证 Spring Security 基础练习：

```bash
mvn -B -pl exercises/spring/security/starter -am test
mvn -B -pl exercises/spring/security/solution -am test
```

验证企业级开发综合复盘练习：

```bash
mvn -B -pl exercises/spring/review/starter -am test
mvn -B -pl exercises/spring/review/solution -am test
```

验证缓存基础练习：

```bash
mvn -B -pl exercises/middleware/cache/starter -am test
mvn -B -pl exercises/middleware/cache/solution -am test
```

验证 Redis 共享缓存练习：

```bash
mvn -B -pl exercises/middleware/redis/starter -am test
mvn -B -pl exercises/middleware/redis/solution -am test
# 按模块 README 启动专用 Redis 后运行真实集成测试：
mvn -B -pl exercises/middleware/redis/solution -am verify -Predis-it -Dredis.port=16389
```

验证消息队列基础练习：

```bash
mvn -B -pl exercises/middleware/messaging/starter -am test
mvn -B -pl exercises/middleware/messaging/solution -am test
# 启动专用 Redis 后执行真实集成测试：
mvn -B -pl exercises/middleware/messaging/solution -am verify -Predis-it -Dredis.port=16389
```

验证搜索基础练习：

```bash
mvn -B -pl exercises/middleware/search/starter -am test
mvn -B -pl exercises/middleware/search/solution -am verify
```

验证 RPC 基础练习：

```bash
mvn -B -pl exercises/middleware/rpc/starter -am test
mvn -B -pl exercises/middleware/rpc/solution -am verify
```

验证中间件综合实践：

```bash
mvn -B -pl exercises/middleware/review/starter -am test
mvn -B -pl exercises/middleware/review/solution -am verify
# 启动专用 Redis 后验证完整链路：
mvn -B -pl exercises/middleware/review/solution -am verify -Predis-it -Dredis.port=16389
```

验证并发基础练习：

```bash
mvn -B -pl exercises/advanced/concurrency/starter -am test
mvn -B -pl exercises/advanced/concurrency/solution -am verify
```

验证 JVM 内存与运行时诊断练习：

```bash
mvn -B -pl exercises/advanced/jvm/starter -am test
mvn -B -pl exercises/advanced/jvm/solution -am verify
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.TaskObservationDemo
```

验证 Java 模块化练习：

```bash
mvn -B -pl exercises/advanced/modules/starter -am test
mvn -B -pl exercises/advanced/modules/solution -am verify
java --module-path exercises/advanced/modules/contract/target/classes:exercises/advanced/modules/solution/target/classes --module io.github.javamastery.exercises.modularity/io.github.javamastery.exercises.modularity.ModularityDemo
```

验证 Java 高级综合复盘：

```bash
mvn -B -pl exercises/advanced/review/starter -am test
mvn -B -pl exercises/advanced/review/solution -am verify
```

验证健康检查与就绪状态：

```bash
mvn -B -pl exercises/cloud/health/starter -am test
mvn -B -pl exercises/cloud/health/solution -am verify
```

Compose 与外部 PostgreSQL 验证（第二条需要 Linux Docker 引擎及 Compose）：

```bash
mvn -B -pl exercises/cloud/postgres/starter,exercises/cloud/postgres/solution -am verify
mvn -B -pl exercises/cloud/postgres/solution -am verify -Pcompose-it
```

验证服务指标与管理端口隔离：

```bash
mvn -B -pl exercises/cloud/metrics/starter,exercises/cloud/metrics/solution -am verify
```

验证跨服务 W3C 上下文和 span 父子关系（不需要 Docker 或采集后端）：

```bash
mvn -B -pl exercises/cloud/tracing/starter,exercises/cloud/tracing/solution -am verify
```

验证下游调用预算、503 限次重试、并发隔离、熔断恢复和中断（不需要 Docker）：

```bash
mvn -B -pl exercises/cloud/resilience/starter,exercises/cloud/resilience/solution -am verify
```

验证真实 Prometheus 采集、查询、告警规则与故障恢复（需要 Docker/Compose）：

```bash
mvn -B -pl exercises/cloud/metrics/solution -am verify -Pprometheus-it
```

验证主项目命令行课程管理：

```bash
mvn -B -pl flagship-project/course-manager-cli -am test
java -cp flagship-project/course-manager-cli/target/classes io.github.javamastery.flagship.cli.CourseManagerApp
```

运行 [Spring Boot 课程管理主项目](flagship-project/course-manager-web/README.md)：

```bash
mvn -B -pl flagship-project/course-manager-web -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

启动文档站：

```bash
npm install --prefix website
npm run docs:dev --prefix website
```

构建并检查文档：

```bash
npm run check:links --prefix website
npm run test:ci --prefix website
npm run check:ci --prefix website
npm run docs:build --prefix website
```

## 从这里开始

- [学习路线](docs/zh-CN/roadmap/index.md)
- [第一个 Java 程序](docs/zh-CN/guide/01-getting-started/01-first-java-program.md)
- [开发环境与 IntelliJ IDEA](docs/zh-CN/guide/01-getting-started/02-development-environment-and-idea.md)
- [变量与数据类型](docs/zh-CN/guide/01-getting-started/03-variables-and-data-types.md)
- [流程控制](docs/zh-CN/guide/01-getting-started/04-control-flow.md)
- [方法](docs/zh-CN/guide/01-getting-started/05-methods.md)
- [数组](docs/zh-CN/guide/01-getting-started/06-arrays.md)
- [字符串与 StringBuilder](docs/zh-CN/guide/01-getting-started/07-strings-and-stringbuilder.md)
- [IntelliJ IDEA 调试](docs/zh-CN/guide/01-getting-started/08-debugging-with-intellij-idea.md)
- [AI 规格工作流选型：Spec Kit、OpenSpec 与 Superpowers](docs/zh-CN/handbook/ai-spec-workflows.md)
- [RAG 工具与平台选型：Kapa.ai、Mastra、MimirQ 与 WeKnora](docs/zh-CN/handbook/rag-platforms.md)
- [Typora 图片上传与图床配置：PicList、Cloudflare R2 与 Markdown 迁移](docs/zh-CN/handbook/typora-image-hosting.md)
- [类与对象](docs/zh-CN/guide/02-java-core/01-classes-and-objects.md)
- [封装](docs/zh-CN/guide/02-java-core/02-encapsulation.md)
- [继承与多态](docs/zh-CN/guide/02-java-core/03-inheritance-and-polymorphism.md)
- [接口](docs/zh-CN/guide/02-java-core/04-interfaces.md)
- [异常处理](docs/zh-CN/guide/02-java-core/05-exceptions.md)
- [集合](docs/zh-CN/guide/02-java-core/06-collections.md)
- [泛型](docs/zh-CN/guide/02-java-core/07-generics.md)
- [文件 I/O](docs/zh-CN/guide/02-java-core/08-file-io.md)
- [日期与时间 API](docs/zh-CN/guide/02-java-core/09-date-time-api.md)
- [Lambda 与 Stream API](docs/zh-CN/guide/02-java-core/10-lambda-streams.md)
- [枚举与常用标准库](docs/zh-CN/guide/02-java-core/11-enums-standard-library.md)
- [Java 核心综合复盘](docs/zh-CN/guide/02-java-core/12-java-core-review.md)
- [测试、Maven 与工程化验证](docs/zh-CN/guide/03-engineering-foundation/01-testing-maven-ci.md)
- [JUnit 5 专项练习](docs/zh-CN/guide/03-engineering-foundation/02-junit5-testing-basics.md)
- [数据结构基础](docs/zh-CN/guide/03-engineering-foundation/03-data-structures-basics.md)
- [算法入门](docs/zh-CN/guide/03-engineering-foundation/04-algorithms-basics.md)
- [网络基础](docs/zh-CN/guide/03-engineering-foundation/05-network-basics.md)
- [操作系统基础](docs/zh-CN/guide/03-engineering-foundation/06-operating-system-basics.md)
- [数据库基础](docs/zh-CN/guide/04-database-web/01-database-basics.md)
- [JDBC 基础](docs/zh-CN/guide/04-database-web/02-jdbc-basics.md)
- [HTTP 基础](docs/zh-CN/guide/04-database-web/03-http-basics.md)
- [Servlet 基础](docs/zh-CN/guide/04-database-web/04-servlet-basics.md)
- [Web 基础综合复盘](docs/zh-CN/guide/04-database-web/05-web-basics-review.md)
- [Spring Boot 基础](docs/zh-CN/guide/05-enterprise-development/01-spring-boot-basics.md)
- [Spring Boot 配置](docs/zh-CN/guide/05-enterprise-development/02-spring-boot-configuration.md)
- [Spring Boot REST 校验](docs/zh-CN/guide/05-enterprise-development/03-spring-boot-rest-validation.md)
- [Spring Boot 分层架构](docs/zh-CN/guide/05-enterprise-development/04-spring-boot-layered-architecture.md)
- [Spring Boot JDBC 与事务](docs/zh-CN/guide/05-enterprise-development/05-spring-boot-jdbc-transactions.md)
- [Spring Boot 日志与请求追踪](docs/zh-CN/guide/05-enterprise-development/06-spring-boot-logging.md)
- [Spring Security 基础](docs/zh-CN/guide/05-enterprise-development/07-spring-boot-security.md)
- [企业级开发综合复盘](docs/zh-CN/guide/05-enterprise-development/08-enterprise-basics-review.md)
- [缓存基础](docs/zh-CN/guide/06-middleware-distributed/01-cache-basics.md)
- [Redis 共享缓存](docs/zh-CN/guide/06-middleware-distributed/02-redis-cache.md)
- [事务提交后缓存失效](docs/zh-CN/guide/06-middleware-distributed/03-cache-commit-invalidation.md)
- [可靠失效与失败恢复](docs/zh-CN/guide/06-middleware-distributed/04-cache-invalidation-outbox.md)
- [消息队列基础](docs/zh-CN/guide/06-middleware-distributed/05-message-queue-basics.md)
- [消费者失败恢复与消息幂等](docs/zh-CN/guide/06-middleware-distributed/06-consumer-recovery-inbox.md)
- [毒消息、重试限制与死信处理](docs/zh-CN/guide/06-middleware-distributed/07-retry-dead-letter.md)
- [可靠发布与 Outbox 衔接](docs/zh-CN/guide/06-middleware-distributed/08-outbox-stream-publishing.md)
- [搜索基础](docs/zh-CN/guide/06-middleware-distributed/09-search-basics.md)
- [RPC 基础](docs/zh-CN/guide/06-middleware-distributed/10-rpc-basics.md)
- [中间件综合实践](docs/zh-CN/guide/06-middleware-distributed/11-middleware-basics-review.md)
- [并发基础与线程任务](docs/zh-CN/guide/07-java-advanced/01-concurrency-basics.md)
- [线程池队列与拒绝策略](docs/zh-CN/guide/07-java-advanced/02-thread-pool-queues.md)
- [锁与复合状态](docs/zh-CN/guide/07-java-advanced/03-locks-composite-state.md)
- [内存模型与安全发布](docs/zh-CN/guide/07-java-advanced/04-memory-model-publication.md)
- [JVM 内存与运行时诊断](docs/zh-CN/guide/07-java-advanced/05-jvm-memory-diagnostics.md)
- [虚拟线程与资源限流](docs/zh-CN/guide/07-java-advanced/06-virtual-thread-limits.md)
- [Java 模块化与依赖边界](docs/zh-CN/guide/07-java-advanced/07-java-module-boundaries.md)
- [JFR 事件与性能观察](docs/zh-CN/guide/07-java-advanced/08-jfr-task-observation.md)
- [Java 高级综合复盘](docs/zh-CN/guide/07-java-advanced/09-advanced-basics-review.md)
- [健康检查与就绪状态](docs/zh-CN/guide/08-microservices-cloud-native/01-service-health-probes.md)
- [优雅停机与在途请求](docs/zh-CN/guide/08-microservices-cloud-native/02-graceful-shutdown.md)
- [可执行 JAR 与外部化配置](docs/zh-CN/guide/08-microservices-cloud-native/03-executable-jar-config.md)
- [容器镜像与非 root 运行](docs/zh-CN/guide/08-microservices-cloud-native/04-container-nonroot.md)
- [Compose 与外部 PostgreSQL](docs/zh-CN/guide/08-microservices-cloud-native/05-compose-postgres.md)
- [Flyway 与数据库版本迁移](docs/zh-CN/guide/08-microservices-cloud-native/06-flyway-migrations.md)
- [构建镜像与归档交付](docs/zh-CN/guide/08-microservices-cloud-native/07-image-delivery.md)
- [服务指标与低基数标签](docs/zh-CN/guide/08-microservices-cloud-native/08-service-metrics.md)
- [Prometheus 采集与查询](docs/zh-CN/guide/08-microservices-cloud-native/09-prometheus-scraping.md)
- [Prometheus 告警规则与验证](docs/zh-CN/guide/08-microservices-cloud-native/10-prometheus-alert-rules.md)
- [链路追踪与上下文传播](docs/zh-CN/guide/08-microservices-cloud-native/11-trace-context-propagation.md)
- [超时预算与受控重试](docs/zh-CN/guide/08-microservices-cloud-native/12-timeout-retry-budget.md)
- [并发隔离与快速失败](docs/zh-CN/guide/08-microservices-cloud-native/13-bulkhead-fail-fast.md)
- [熔断与半开恢复](docs/zh-CN/guide/08-microservices-cloud-native/14-circuit-breaker-recovery.md)
- [CI 分层验证与构建门禁](docs/zh-CN/guide/08-microservices-cloud-native/15-layered-ci-gates.md)
- [CI 失败证据与诊断](docs/zh-CN/guide/08-microservices-cloud-native/16-ci-failure-evidence.md)
- [Maven 依赖审计与升级验证](docs/zh-CN/guide/08-microservices-cloud-native/17-dependency-audit.md)
- [蓝绿发布与回滚演练](docs/zh-CN/guide/08-microservices-cloud-native/18-blue-green-release.md)
- [数据库扩展、收缩与应用回滚](docs/zh-CN/guide/08-microservices-cloud-native/19-schema-rollout.md)
- [微服务与云原生综合复盘](docs/zh-CN/guide/08-microservices-cloud-native/20-cloud-native-review.md)
- [成绩统计器练习](exercises/basics/language/README.md)
- [面向对象练习](exercises/basics/oop/README.md)
- [JUnit 5 专项练习模块](exercises/foundation/testing/README.md)
- [数据结构基础练习](exercises/foundation/structures/README.md)
- [算法入门练习](exercises/foundation/algorithms/README.md)
- [网络基础练习](exercises/foundation/network/README.md)
- [操作系统基础练习](exercises/foundation/os/README.md)
- [数据库基础练习](exercises/web/database/README.md)
- [JDBC 基础练习](exercises/web/jdbc/README.md)
- [HTTP 基础练习](exercises/web/http/README.md)
- [Servlet 基础练习](exercises/web/servlet/README.md)
- [Web 基础综合练习](exercises/web/review/README.md)
- [Spring Boot 基础练习](exercises/spring/boot/README.md)
- [Spring Boot 配置练习](exercises/spring/config/README.md)
- [Spring Boot REST 校验练习](exercises/spring/validation/README.md)
- [Spring Boot 分层架构练习](exercises/spring/layers/README.md)
- [Spring Boot JDBC 与事务练习](exercises/spring/transactions/README.md)
- [Spring Boot 日志与请求追踪练习](exercises/spring/logging/README.md)
- [Spring Security 基础练习](exercises/spring/security/README.md)
- [企业级开发综合复盘练习](exercises/spring/review/README.md)
- [缓存基础练习](exercises/middleware/cache/README.md)
- [Redis 共享缓存练习](exercises/middleware/redis/README.md)
- [消息队列基础练习](exercises/middleware/messaging/README.md)
- [搜索基础练习](exercises/middleware/search/README.md)
- [RPC 基础练习](exercises/middleware/rpc/README.md)
- [中间件综合实践练习](exercises/middleware/review/README.md)
- [并发基础练习](exercises/advanced/concurrency/README.md)
- [JVM 基础练习](exercises/advanced/jvm/README.md)
- [Java 模块化练习](exercises/advanced/modules/README.md)
- [Java 高级综合复盘练习](exercises/advanced/review/README.md)
- [健康检查与就绪状态练习](exercises/cloud/health/README.md)
- [Compose 与 PostgreSQL 练习](exercises/cloud/postgres/README.md)
- [服务指标与可观测性练习](exercises/cloud/metrics/README.md)
- [链路追踪与上下文传播练习](exercises/cloud/tracing/README.md)
- [下游调用保护练习](exercises/cloud/resilience/README.md)
- [CI 门禁与失败取证练习](exercises/ci/gates/README.md)
- [命令行课程管理主项目](flagship-project/README.md)
- [Spring Boot 课程管理实战](docs/zh-CN/projects/course-manager-web.md)
- [Vue 课程工作台实战](docs/zh-CN/projects/course-manager-ui.md)
- [课程分页查询](docs/zh-CN/projects/course-pagination.md)
- [写作规范](docs/zh-CN/writing-guide.md)
- [主项目演进路线](docs/zh-CN/projects/flagship-roadmap.md)
- [贡献指南](CONTRIBUTING.md)

## 仓库结构

```text
docs/               课程、手册、路线和项目文档
examples/           可独立运行的知识点示例
exercises/          按 8 个阶段分组的练习，见 exercises/README.md
mini-projects/      阶段性小项目
flagship-project/   贯穿式主项目
website/            VitePress 文档站
```

练习目录已按阶段收拢并缩短名称，例如 `exercises/spring/transactions`、`exercises/cloud/health`。保留 starter/solution、Maven artifactId 和 Java 包名；详细分组与运行方式见[练习索引](exercises/README.md)。

## 内容状态

- `planned`：已规划，尚不可学习
- `draft`：编写中，内容可能变化
- `learning-ready`：内容完整，可用于学习
- `verified`：已在声明的技术版本上复核和验证

默认学习导航只展示 `learning-ready` 和 `verified` 内容。

## 参与贡献

欢迎提交勘误、内容建议、练习、示例和项目改进。较大的新增主题请先创建 Issue，确认范围后再实现。提交前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 许可证

- 代码及构建配置采用 [Apache License 2.0](LICENSE-CODE)。
- 原创文档和图示采用 [CC BY 4.0](LICENSE-DOCS)。
- 第三方素材遵循其各自声明的许可证。
