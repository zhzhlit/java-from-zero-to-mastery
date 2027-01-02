---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-06-26"
---

# Java 学习路线图

本路线采用十个阶段推进。每个主题必须标注内容状态，方便学习者判断是否可直接使用。

## 内容状态标签

- `planned`：已纳入计划，但未进入默认导航，也不承诺可学习。
- `draft`：已有初稿，结构和示例仍可能调整。
- `learning-ready`：目标、示例、练习和复习题齐备，可用于学习。
- `verified`：示例已在 Java 21 环境验证，表述经过复核。

## 十阶段路线

| 阶段 | 前置知识 | 阶段目标 | 交付物或验收结果 |
| --- | --- | --- | --- |
| 1. 开发准备 | 基本电脑操作、命令行概念 | 搭建 JDK 21、Maven、IDE、Git 与本地运行环境 | 能 clone 项目、运行测试、提交一次规范变更 |
| 2. Java 基础 | 开发环境可用 | 掌握语法、类型、控制流、方法、数组、字符串和简单调试 | 完成可运行的小程序与基础练习 |
| 3. Java 核心 | Java 基础 | 掌握面向对象、异常、集合、泛型、I/O、时间 API 和常用标准库 | 能设计小型模块并解释关键 API 选择 |
| 4. 计算机与工程基础 | Java 核心 | 建立数据结构、算法、网络、操作系统、测试和构建基础 | 能用 Java 实现常见结构，并为代码补充测试 |
| 5. 数据库与 Web | 工程基础、SQL 入门 | 掌握关系数据库、JDBC、HTTP、Servlet 与 Web 基础 | 能实现一个含持久化的简单 Web 功能 |
| 6. 企业级开发 | 数据库与 Web | 掌握 Spring Boot、配置、分层架构、事务、校验、日志和安全基础 | 能交付一个可测试、可配置的业务服务 |
| 7. 中间件与分布式 | 企业级开发 | 理解缓存、消息队列、搜索、RPC、一致性和分布式故障处理 | 能说明组件边界，并实现一个异步或缓存场景 |
| 8. Java 高级 | Java 核心、工程基础 | 深入并发、JVM、性能分析、内存模型、虚拟线程和模块化 | 能定位性能或并发问题，并给出可验证优化 |
| 9. 微服务与云原生 | 企业级开发、分布式基础 | 掌握服务治理、容器、配置、观测性、CI/CD 和弹性设计 | 能部署一个可观测的微服务示例 |
| 10. 扩展方向 | 前九阶段核心能力 | 面向架构、数据工程、Android、工具开发、开源协作等方向延伸 | 形成个人方向项目、技术文章或贡献记录 |

默认导航只收录 `learning-ready` 或 `verified` 内容。`planned` 和空主题只能出现在路线图或维护计划中。

## 当前可学习内容

第 1 至 9 阶段按顺序学习。主项目从第 80 课开始，可在完成企业级开发后穿插练习。第 10 阶段从第 112 课开始，可按兴趣选学。

### 阶段 1：开发准备

运行第一个程序，确认 IDE 和命令行使用同一套 JDK。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics)

1. [第一个 Java 程序](../guide/01-getting-started/01-first-java-program.md)
2. [开发环境与 IntelliJ IDEA](../guide/01-getting-started/02-development-environment-and-idea.md)

### 阶段 2：Java 基础

完成数组与字符串练习，使用断点解释一次循环。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics/language)

3. [变量与数据类型](../guide/01-getting-started/03-variables-and-data-types.md)
4. [流程控制](../guide/01-getting-started/04-control-flow.md)
5. [方法](../guide/01-getting-started/05-methods.md)
6. [数组](../guide/01-getting-started/06-arrays.md)
7. [字符串与 StringBuilder](../guide/01-getting-started/07-strings-and-stringbuilder.md)
8. [IntelliJ IDEA 调试](../guide/01-getting-started/08-debugging-with-intellij-idea.md)

### 阶段 3：Java 核心

用对象和集合建模，验证异常输入和文件读写。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics/oop)

9. [类与对象](../guide/02-java-core/01-classes-and-objects.md)
10. [封装](../guide/02-java-core/02-encapsulation.md)
11. [继承与多态](../guide/02-java-core/03-inheritance-and-polymorphism.md)
12. [接口](../guide/02-java-core/04-interfaces.md)
13. [异常处理](../guide/02-java-core/05-exceptions.md)
14. [集合](../guide/02-java-core/06-collections.md)
15. [泛型](../guide/02-java-core/07-generics.md)
16. [文件 I/O](../guide/02-java-core/08-file-io.md)
17. [日期与时间 API](../guide/02-java-core/09-date-time-api.md)
18. [Lambda 与 Stream API](../guide/02-java-core/10-lambda-streams.md)
19. [枚举与常用标准库](../guide/02-java-core/11-enums-standard-library.md)
20. [Java 核心综合复盘](../guide/02-java-core/12-java-core-review.md)

### 阶段 4：计算机与工程基础

为算法补齐边界用例，用 Maven 运行测试。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation)

21. [测试、Maven 与工程化验证](../guide/03-engineering-foundation/01-testing-maven-ci.md)
22. [JUnit 5 专项练习](../guide/03-engineering-foundation/02-junit5-testing-basics.md)
23. [数据结构基础](../guide/03-engineering-foundation/03-data-structures-basics.md)
24. [算法入门](../guide/03-engineering-foundation/04-algorithms-basics.md)
25. [网络基础](../guide/03-engineering-foundation/05-network-basics.md)
26. [操作系统基础](../guide/03-engineering-foundation/06-operating-system-basics.md)

### 阶段 5：数据库与 Web

用 JDBC 保存数据，通过 HTTP 查询并验证错误响应。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web)

27. [数据库基础](../guide/04-database-web/01-database-basics.md)
28. [JDBC 基础](../guide/04-database-web/02-jdbc-basics.md)
29. [HTTP 基础](../guide/04-database-web/03-http-basics.md)
30. [Servlet 基础](../guide/04-database-web/04-servlet-basics.md)
31. [Web 基础综合复盘](../guide/04-database-web/05-web-basics-review.md)

### 阶段 6：企业级开发

验证报名接口的权限、事务回滚和请求日志。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring)

32. [Spring Boot 基础](../guide/05-enterprise-development/01-spring-boot-basics.md)
33. [Spring Boot 配置](../guide/05-enterprise-development/02-spring-boot-configuration.md)
34. [Spring Boot REST 校验](../guide/05-enterprise-development/03-spring-boot-rest-validation.md)
35. [Spring Boot 分层架构](../guide/05-enterprise-development/04-spring-boot-layered-architecture.md)
36. [Spring Boot JDBC 与事务](../guide/05-enterprise-development/05-spring-boot-jdbc-transactions.md)
37. [Spring Boot 日志与请求追踪](../guide/05-enterprise-development/06-spring-boot-logging.md)
38. [Spring Security 基础](../guide/05-enterprise-development/07-spring-boot-security.md)
39. [企业级开发综合复盘](../guide/05-enterprise-development/08-enterprise-basics-review.md)

### 阶段 7：中间件与分布式

复现重复投递，验证幂等处理与失败恢复。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware)

40. [缓存基础](../guide/06-middleware-distributed/01-cache-basics.md)
41. [Redis 共享缓存](../guide/06-middleware-distributed/02-redis-cache.md)
42. [事务提交后缓存失效](../guide/06-middleware-distributed/03-cache-commit-invalidation.md)
43. [可靠失效与失败恢复](../guide/06-middleware-distributed/04-cache-invalidation-outbox.md)
44. [消息队列基础](../guide/06-middleware-distributed/05-message-queue-basics.md)
45. [消费者失败恢复与消息幂等](../guide/06-middleware-distributed/06-consumer-recovery-inbox.md)
46. [毒消息、重试限制与死信处理](../guide/06-middleware-distributed/07-retry-dead-letter.md)
47. [可靠发布与 Outbox 衔接](../guide/06-middleware-distributed/08-outbox-stream-publishing.md)
48. [搜索基础](../guide/06-middleware-distributed/09-search-basics.md)
49. [RPC 基础](../guide/06-middleware-distributed/10-rpc-basics.md)
50. [中间件综合实践](../guide/06-middleware-distributed/11-middleware-basics-review.md)

### 阶段 8：Java 高级

限制并发资源，使用 JFR 解释一次运行结果。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced)

51. [并发基础与线程任务](../guide/07-java-advanced/01-concurrency-basics.md)
52. [线程池队列与拒绝策略](../guide/07-java-advanced/02-thread-pool-queues.md)
53. [锁与复合状态](../guide/07-java-advanced/03-locks-composite-state.md)
54. [内存模型与安全发布](../guide/07-java-advanced/04-memory-model-publication.md)
55. [JVM 内存与运行时诊断](../guide/07-java-advanced/05-jvm-memory-diagnostics.md)
56. [虚拟线程与资源限流](../guide/07-java-advanced/06-virtual-thread-limits.md)
57. [Java 模块化与依赖边界](../guide/07-java-advanced/07-java-module-boundaries.md)
58. [JFR 事件与性能观察](../guide/07-java-advanced/08-jfr-task-observation.md)
59. [Java 高级综合复盘](../guide/07-java-advanced/09-advanced-basics-review.md)

### 阶段 9：微服务与云原生

完成健康检查、指标采集与回滚演练。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud)

60. [健康检查与就绪状态](../guide/08-microservices-cloud-native/01-service-health-probes.md)
61. [优雅停机与在途请求](../guide/08-microservices-cloud-native/02-graceful-shutdown.md)
62. [可执行 JAR 与外部化配置](../guide/08-microservices-cloud-native/03-executable-jar-config.md)
63. [容器镜像与非 root 运行](../guide/08-microservices-cloud-native/04-container-nonroot.md)
64. [Compose 与外部 PostgreSQL](../guide/08-microservices-cloud-native/05-compose-postgres.md)
65. [Flyway 与数据库版本迁移](../guide/08-microservices-cloud-native/06-flyway-migrations.md)
66. [构建镜像与归档交付](../guide/08-microservices-cloud-native/07-image-delivery.md)
67. [服务指标与低基数标签](../guide/08-microservices-cloud-native/08-service-metrics.md)
68. [Prometheus 采集与查询](../guide/08-microservices-cloud-native/09-prometheus-scraping.md)
69. [Prometheus 告警规则与验证](../guide/08-microservices-cloud-native/10-prometheus-alert-rules.md)
70. [链路追踪与上下文传播](../guide/08-microservices-cloud-native/11-trace-context-propagation.md)
71. [超时预算与受控重试](../guide/08-microservices-cloud-native/12-timeout-retry-budget.md)
72. [并发隔离与快速失败](../guide/08-microservices-cloud-native/13-bulkhead-fail-fast.md)
73. [熔断与半开恢复](../guide/08-microservices-cloud-native/14-circuit-breaker-recovery.md)
74. [CI 分层验证与构建门禁](../guide/08-microservices-cloud-native/15-layered-ci-gates.md)
75. [CI 失败证据与诊断](../guide/08-microservices-cloud-native/16-ci-failure-evidence.md)
76. [Maven 依赖审计与升级验证](../guide/08-microservices-cloud-native/17-dependency-audit.md)
77. [蓝绿发布与回滚演练](../guide/08-microservices-cloud-native/18-blue-green-release.md)
78. [数据库扩展、收缩与应用回滚](../guide/08-microservices-cloud-native/19-schema-rollout.md)
79. [微服务与云原生综合复盘](../guide/08-microservices-cloud-native/20-cloud-native-review.md)

### 主项目实战

从课程 API 开始，逐步接入工作台，再到搜索压测、微服务拆分、集群验收和学习助手。 [演进路线](../projects/flagship-roadmap.md) · 选择「源码」查看该课首次发布时的完整仓库。

80. [主项目实战：Spring Boot 课程管理](../projects/course-manager-web.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e2975b9e98dc8c51c76a7e3f3833bb53eb228a11)
81. [主项目实战：Vue 课程工作台](../projects/course-manager-ui.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/9e6597cc864a802a1fd4a5baec5c2345e2140b64)
82. [主项目实战：课程分页查询](../projects/course-pagination.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/69ec5313228485128b55247c8b6bbc14f6b0fe1a)
83. [主项目实战：登录与个人进度](../projects/learner-sessions.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/3997c1d7964e4b018dd4cad0a8d24b60a0258888)
84. [主项目实战：跨域会话与预检](../projects/course-cors.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/d6348aeaf3300b1767e5c5e02ae789f7ef25f100)
85. [主项目实战：Redis 课程详情缓存](../projects/course-detail-cache.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/c2420b2a49117030bd15b5d3cdd36dad3940d71e)
86. [主项目实战：课程搜索与排序](../projects/course-search.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/b1fcfa39f59f35a083edde5f68c6cad68eb3064e)
87. [主项目实战：异步学习统计](../projects/progress-stats.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/7c1973f0c2a2cd0a0432221a2f24c7a9cf14a45a)
88. [主项目实战：工作台统计刷新](../projects/stats-ui.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/8601567fdb728aa3ad8a73dbd17539730017d948)
89. [主项目实战：异步结课通知](../projects/completion-notices.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/d0cd038b5075a8bbc561a1e09777cb606cbc267d)
90. [主项目实战：工作台结课通知](../projects/notices-ui.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/727886ceecf08a0e0120aaeafc5f74087ff874e0)
91. [主项目实战：失败统计任务重试](../projects/stats-retry.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/43fd689413a6b97ebdee4354ddc7375051ef7a8e)
92. [主项目实战：工作台统计重试](../projects/retry-ui.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/15b83f8089fcf9b0f97fc412e1d220a545ec0073)
93. [主项目实战：Redis Streams 统计消费](../projects/stats-stream.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/11ef7ea088ea94c65668a818f3cf82636e42938f)
94. [主项目实战：课程搜索压测基线](../projects/catalog-baseline.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/6d83956546c726edbe7d7fcfd91a9a06dca2ae8f)
95. [主项目实战：Lucene 索引排序与性能对比](../projects/search-sort.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/3aef6bb82185844dfcc4b2187f3b6ca108d1c87b)
96. [主项目实战：课程详情缓存击穿保护](../projects/cache-singleflight.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/78000523238b2b707d6ccc156e28bfcc15f81d16)
97. [主项目实战：拆出只读课程目录服务](../projects/catalog-service.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/5da81c81a6958d04498b9294a933f55b22d1d88d)
98. [主项目实战：目录调用超时、重试与降级](../projects/catalog-resilience.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/266230125031f2de4cd06a9647a966cce3d9296e)
99. [主项目实战：网关路由与统一入口](../projects/course-gateway.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/837a3862b0f96b9c2f4591cfe132756c0addbff0)
100. [主项目实战：微服务拆分复盘](../projects/service-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/b7134b83feebcdb88bdb03ea39914e827f4141a1)
101. [主项目实战：目录服务容器化与健康探针](../projects/catalog-image.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/7560d7ff817e76b57628edd17a08ac5d6265d0df)
102. [主项目实战：三服务 Compose 编排](../projects/course-compose.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/1892ec3a4f595196f43caca4e59f1a654d8db043)
103. [主项目实战：本地 Kubernetes 部署与配置](../projects/course-kubernetes.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/857f14fcedbae5ec0dca8fea0e0138b50b12e7fc)
104. [主项目实战：集群部署验收与证据](../projects/kind-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/aad08f7e1c6a500565993a834e936acebca4dcb0)
105. [主项目实战：课程原文检索与引用](../projects/lesson-retrieval.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/4b4f42d67c51f8ca87cb4c1843b357aecaf08acc)
106. [主项目实战：工作台学习助手与引用跳转](../projects/lesson-assistant.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/3981cd71d763e41cd9b917607257f3f8df230a44)
107. [主项目实战：课程检索评估](../projects/lesson-evaluation.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/3ba76f2f51f2f068f69cb6d69e9f5f60faa82b37)
108. [主项目实战：课程向量检索与拒答](../projects/lesson-vectors.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/1274f48680560a01c200783cd41755a43252be45)
109. [主项目实战：基于讲义的本地模型讲解](../projects/lesson-rag.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e29dd3b1ef98374748f487e2ef5784ec5e4a5189)
110. [主项目实战：工作台讲解与原文核对](../projects/assistant-explanations.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/7bd0e41cf624996435c9eca92c66a98247bca44e)
111. [主项目实战：学习助手复核记录与统计](../projects/assistant-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/303127a33dde4a5f3ffc9bd2559f3c7fff11a782)

### 阶段 10：扩展方向

工具开发：把前面构建的 JAR 作为输入，交付一个有参数、输出和退出码约定的独立工具。 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions)

112. [命令行工具：检查 JAR 清单](../guide/09-extensions/01-jar-inspector.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/559e12486dcda49d59a7fb7b8e522b95af960d69)
113. [检查类文件版本与多版本 JAR](../guide/09-extensions/02-jar-release.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/742da33056334afe36e202d8c1f91bde47c5d056)
114. [检查 Spring Boot 内嵌依赖](../guide/09-extensions/03-boot-libraries.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/5bebc7af533e8678561c768aeb00bb4594e11959)
115. [命令行工具交付验收](../guide/09-extensions/04-jar-cli-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/64afc7130167760a0acf1404def346153b78ae48)

数据工程：从合成学习事件出发，建立输入契约并验证数据质量。

116. [学习事件导入与坏行隔离](../guide/09-extensions/05-event-ingestion.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/44c5fb8f23f6c3534eeca64c608d2d29163126c0)
117. [事件去重与学习日报](../guide/09-extensions/06-daily-learning.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/1f8324e9474c2306c698b9bbdb6f2154d44eb0e8)
118. [学习日报的原子发布](../guide/09-extensions/07-report-publication.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e54b21d380108151fc58e7f89ace661c2b1b9d60)
119. [迟到事件与多文件重算](../guide/09-extensions/08-batch-replay.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/df6d4fe8b09095634c737b64831cc949156b11ea)
120. [批次清单与数据质量校验](../guide/09-extensions/09-batch-manifest.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/91091235b16e72d917f0393953750d968a8d391b)
121. [学习日报逐项对账](../guide/09-extensions/10-report-reconciliation.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/51ee18d66dbbd20ed6a0201b0d1343638a8d2a7c)
122. [数据工程综合验收](../guide/09-extensions/11-data-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/9720d7dcd38a23d277141a20668f348452ab7a92)

架构设计：用同一个报名用例验证不同存储实现的行为。

123. [课程报名的端口与适配器](../guide/09-extensions/12-enrollment-ports.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/a1c8499273fff542240864141c4720bb17f985be)
124. [JDBC 名单适配器与事务回滚](../guide/09-extensions/13-jdbc-roster.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/c0c7b9e6486209ab3f8a8b2229f678ba149b6ff0)
125. [报名存储契约与并发验证](../guide/09-extensions/14-store-contract.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/c2bbd4e819ed8318134ce2de70ba817a2572f5dd)
126. [报名冲突与有限重试](../guide/09-extensions/15-enrollment-retry.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/a55a6676b597a66eb381233297cf16e6495ac1e6)
127. [报名架构综合验收](../guide/09-extensions/16-enrollment-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/69965df200d5d976f7535910e02c5b37f1ae7689)

Android：从课程列表出发，用纯 Java 验证页面状态和异步交互。

128. [Android 课程列表的页面状态](../guide/09-extensions/17-android-state.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/f282fdac937b8adadd5b7fa5248feb483a6f5b36)
129. [Android 后台加载与界面回调](../guide/09-extensions/18-android-loader.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/9b4c61d95a25f70a842531dcc11376400aa41b49)
130. [Android 页面重建与状态绑定](../guide/09-extensions/19-android-binding.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/79ef568c8bb72e4c9e0ea23532b8b1d1a325cee7)
131. [Android 刷新取消与状态回退](../guide/09-extensions/20-android-cancel.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/98dc602f808b48928323d980a580192c4e52e031)
132. [Android 课程列表综合验收](../guide/09-extensions/21-android-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/c9a20e28792f3afdc654172b3edc5b8db00ee151)

开源协作：从可复现的问题出发，提交范围明确、可独立验证的修改。

133. [开源协作：最小复现与回归验证](../guide/09-extensions/22-contribution-repro.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/800236e3d6c5ebd04729c3b1b0c1dec0c8cbda39)
134. [开源协作：公共 API 兼容性](../guide/09-extensions/23-contribution-compatibility.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/202f0b43e0e3e96a41f825b3bde4586a383499e3)
135. [开源协作：自动验证二进制兼容性](../guide/09-extensions/24-contribution-binary-check.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/603d7b0b6dffb4f186cd564ccdbadbf555a88740)
136. [开源协作：用发布 JAR 验证旧客户端](../guide/09-extensions/25-contribution-jar-check.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/997f9c0e7af95a6744cd4787fb30432ebcae47a8)
137. [开源协作：发布验收与失败证据](../guide/09-extensions/26-contribution-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/0dc09b3ecf72b27043394c9c0d91d607fd4b24d9)

结业项目：把核心 Java、数据校验、架构边界和发布验收串成一次可交付的目录导入。

138. [结业项目：课程目录导入预检](../guide/09-extensions/27-capstone-catalog.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/d4d73007c959c0f5115f93188f9eab17c837b32d)
139. [结业项目：原子发布课程目录](../guide/09-extensions/28-capstone-publish.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/86495b246f67551d9b4e611d537af87e6a2162a6)
140. [结业项目：可执行目录发布命令](../guide/09-extensions/29-capstone-cli.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/d9a1ecfa1f29d30292d429b6f10d50d7fdbfe3c1)
141. [结业项目：可执行 JAR 端到端验收](../guide/09-extensions/30-capstone-acceptance.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/855c374dccda50eb0ce465bf320647c30af13e4b)
142. [结业项目：只读目录预检命令](../guide/09-extensions/31-capstone-check.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/8f521e9aa44a1f4f68791b28d590a9b1b69906f9)
143. [结业项目：目录发布回退演练](../guide/09-extensions/32-capstone-recovery.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/bac0c684e02339ce31d7e55ed7a0cbe8c1ce84dd)
144. [结业项目：独立验收交付 JAR](../guide/09-extensions/33-capstone-delivery.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/f9b4d6250adf3a2468cfe7b5648ca7c5b0972a83)
145. [结业项目：发布中的并发读验收](../guide/09-extensions/34-capstone-visibility.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/322561365066f594157823dc8c9ca0578bb162ce)
146. [结业项目：比较两版课程目录](../guide/09-extensions/35-capstone-diff.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/2b2c78006092b2a231e3629b9d31c00a1ebf600d)
147. [结业项目：UTF-8 输入兼容](../guide/09-extensions/36-capstone-encoding.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/27361c6d6121cadab53463b527b61e21747c4287)
148. [结业项目：综合交付验收](../guide/09-extensions/37-capstone-review.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/6daa1833c9409616986f849cbba44d28894cfc19)

### 主项目进阶

149. [主项目实战：课程详情的条件 GET](../projects/catalog-conditional-get.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/6dbdacd9973b13615ac75410ceb9891c3f69ef45)
150. [主项目实战：目录客户端重新验证](../projects/catalog-revalidation.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e07e1508df0fe8bdcc4cc2e1b1d59a84231856a8)
151. [主项目实战：目录条件请求的响应契约](../projects/catalog-validator-contract.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/6581f51f4663e8ebd292a96a7b47488581c5ff88)
152. [主项目实战：网关转发公开目录条件请求](../projects/gateway-conditional-get.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/f39a594a95f92bc6841360263e4e27419fba39ce)
153. [主项目实战：目录响应正文的传输基线](../projects/catalog-transfer-baseline.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/166c62cfe41999e2192fea2659744844c2a17dab)
154. [主项目实战：预生成目录响应快照](../projects/catalog-response-snapshots.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/822f5067dec720a6ccafed2e1fd96bb4c5c09edf)
155. [主项目实战：启动时加载外部目录快照](../projects/catalog-external-snapshot.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/aab17d9c56ee658c91d8137367b465d1fccc1a25)
156. [主项目实战：目录换版与回退联调](../projects/catalog-snapshot-rollover.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/5a4ff16b0a3d3ba547f8f72bd4ad10766f332cae)
157. [主项目实战：离线预检目录快照](../projects/catalog-offline-check.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/9c448f68fecbc6a53a241871ed83b2373a4a15aa)
158. [主项目实战：目录换版兼容审查](../projects/catalog-upgrade-check.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/79fe1056d1d63cddbbba4bfd776f09e9ce29cd6a)
159. [主项目实战：目录发布前门禁演练](../projects/catalog-release-gate.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/adcc509a2d650f52c33cda76f880ebb8fa883a92)

### 工程效率进阶

160. [工具开发：查找并运行 Maven 练习模块](../guide/09-extensions/38-reactor-lookup.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/3254478fce7c899c9aef379f17cc58b2fadd507f)
161. [工具开发：配对查找 starter 与 solution](../guide/09-extensions/39-reactor-pairs.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/7644ad5937b740016a4349d4e52fd2cdae364d73)
162. [工具开发：交付可执行的模块查询工具](../guide/09-extensions/40-reactor-delivery.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/2feb33fec5674dea9f09f18ddd619bedd2cb31db)
163. [工具开发：导出练习配对清单](../guide/09-extensions/41-reactor-inventory.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/afb5cf4b1636dfd167c60f05389fb0a2c98d1f63)
164. [工具开发：检查练习目录完整性](../guide/09-extensions/42-reactor-pair-audit.md) · [源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e76d899f0026a9b032d11f212c0756221bad80d6)
165. [工具开发：发现未登记的练习](../guide/09-extensions/43-reactor-unlisted-exercises.md)

Java 核心、工程基础、数据库与 Web、企业级开发、中间件、Java 高级及微服务与云原生均已有递进练习与综合复盘。[主项目](../projects/flagship-roadmap.md) 已支持课程分页、登录、个人进度隔离、跨域直连、可选 Redis 详情缓存、Lucene 课程检索和异步学习统计。
