# 练习索引

按学习阶段组织，练习名称只保留主题，避免重复的 spring-boot、service 和 basics 前后缀。

| 阶段 | 目录 | 练习 |
| --- | --- | --- |
| Java 基础与核心 | [basics/](basics/) | [methods](basics/methods/README.md)、[language](basics/language/README.md)、[oop](basics/oop/README.md) |
| 工程基础 | [foundation/](foundation/) | [testing](foundation/testing/README.md)、[structures](foundation/structures/README.md)、[algorithms](foundation/algorithms/README.md)、[network](foundation/network/README.md)、[os](foundation/os/README.md) |
| 数据库与 Web | [web/](web/) | [database](web/database/README.md)、[jdbc](web/jdbc/README.md)、[http](web/http/README.md)、[servlet](web/servlet/README.md)、[review](web/review/README.md) |
| Spring 企业开发 | [spring/](spring/) | [boot](spring/boot/README.md)、[config](spring/config/README.md)、[validation](spring/validation/README.md)、[layers](spring/layers/README.md)、[transactions](spring/transactions/README.md)、[logging](spring/logging/README.md)、[security](spring/security/README.md)、[review](spring/review/README.md) |
| 中间件与分布式 | [middleware/](middleware/) | [cache](middleware/cache/README.md)、[redis](middleware/redis/README.md)、[messaging](middleware/messaging/README.md)、[search](middleware/search/README.md)、[rpc](middleware/rpc/README.md)、[review](middleware/review/README.md) |
| Java 高级 | [advanced/](advanced/) | [concurrency](advanced/concurrency/README.md)、[jvm](advanced/jvm/README.md)、[modules](advanced/modules/README.md)、[review](advanced/review/README.md) |
| 微服务与云原生 | [cloud/](cloud/) | [health](cloud/health/README.md)、[postgres](cloud/postgres/README.md)、[metrics](cloud/metrics/README.md)、[tracing](cloud/tracing/README.md)、[resilience](cloud/resilience/README.md)、[deploy](cloud/deploy/README.md)、[review](cloud/review/README.md)（后两项使用 Node 22） |
| CI 工程练习 | [ci/](ci/) | [gates](ci/gates/README.md)、[deps](ci/deps/README.md)（Node 22，不是 Maven 模块） |
| 扩展方向 | [extensions/](extensions/) | [jar](extensions/jar/README.md)、[data](extensions/data/README.md)、[architecture](extensions/architecture/README.md)、[android](extensions/android/README.md)、[contribution](extensions/contribution/README.md)、[capstone](extensions/capstone/README.md) |

每项练习仍保留 README、starter 和 solution；Java 的标准 src/main/java、src/test/java 和包名不变。RPC、模块化等练习原有的 contract 子模块也保留。

## 运行

只记得主题时，先用[模块查找工具](../docs/zh-CN/guide/09-extensions/38-reactor-lookup.md)按关键词查询当前 Maven 路径和 `artifactId`，再选择对应的 starter 或 solution。

想同时定位骨架和参考实现时，使用 [`--pair` 配对查找](../docs/zh-CN/guide/09-extensions/39-reactor-pairs.md)，结果的第二列可直接用作 Maven 的 `-pl` 参数。

已有工具 JAR 时，可用 [`--reactor` 入口](../docs/zh-CN/guide/09-extensions/40-reactor-delivery.md)查询指定仓库，不需要工具源码。

想浏览整个阶段时，用 [`--list-pairs`](../docs/zh-CN/guide/09-extensions/41-reactor-inventory.md)输出按主题排序的配对清单。

维护练习时，可用 [`--check-pairs`](../docs/zh-CN/guide/09-extensions/42-reactor-pair-audit.md)检查反应堆里的 starter、solution 和主题 README。Java CI 对 `exercises/` 执行同一检查。

审计还会[发现目录已存在但未纳入反应堆的练习](../docs/zh-CN/guide/09-extensions/43-reactor-unlisted-exercises.md)，普通查询不会把它们列成可构建模块。

在仓库根目录验证全部 Java 模块：

```bash
mvn -B clean verify
```

按路径选择一个练习：

```bash
mvn -B -pl exercises/spring/transactions/solution -am verify
```

也可以用未改变的 artifactId，不依赖物理目录层级：

```bash
mvn -B -pl :spring-boot-jdbc-transactions-solution -am verify
```

不要把 Maven 的目录分组理解成新的依赖边界。分组 POM 只组织构建，原有 artifactId、版本、父 POM 和依赖契约保持不变；跨练习依赖仍使用 -am 一起构建。

CI 练习见 [构建门禁与失败取证](ci/gates/README.md) 和 [Maven 依赖审计](ci/deps/README.md)，各 Java 主题的运行命令见对应练习 README。需要 Redis 或 Docker 的显式 profile 仍按各模块文档运行。

## 路径迁移

原有平铺路径已改为阶段路径，例如：

- `exercises/spring-boot-jdbc-transactions` 改为 `exercises/spring/transactions`。
- `exercises/service-health-basics` 改为 `exercises/cloud/health`。
- `exercises/redis-cache` 改为 `exercises/middleware/redis`。
- `exercises/ci-quality-gates` 改为 `exercises/ci/gates`。

Maven artifactId 和 Java 主类名不变，课程站 URL 不变。旧的本地命令或书签需要使用新路径；没有增加旧目录软链接，以免保留两套目录造成混淆。

## 分阶段验证命令

在仓库根目录执行。展开对应阶段，按需选择 starter 或 solution；外部服务验证需要先准备对应环境。

<details>
<summary>Java 基础与核心</summary>

验证 Java 基础示例与练习：

```bash
mvn -B -pl examples/java-basics -am test
mvn -B -pl exercises/basics/methods/starter -am compile
mvn -B -pl exercises/basics/methods/solution -am test
mvn -B -pl exercises/basics/language/starter -am compile
mvn -B -pl exercises/basics/language/solution -am test
```

验证 Java 核心示例与面向对象练习：

```bash
mvn -B -pl examples/java-core -am test
mvn -B -pl exercises/basics/oop/starter -am compile
mvn -B -pl exercises/basics/oop/solution -am test
```

</details>

<details>
<summary>工程基础</summary>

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

</details>

<details>
<summary>数据库与 Web</summary>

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

</details>

<details>
<summary>Spring 企业开发</summary>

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

</details>

<details>
<summary>中间件与分布式</summary>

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

</details>

<details>
<summary>Java 高级</summary>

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

</details>

<details>
<summary>微服务与云原生</summary>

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

</details>
