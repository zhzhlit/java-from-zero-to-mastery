# 练习索引

按学习阶段组织，练习名称只保留主题，避免重复的 spring-boot、service 和 basics 前后缀。

| 阶段 | 目录 | 练习 |
| --- | --- | --- |
| Java 基础与核心 | `basics/` | methods、language、oop |
| 工程基础 | `foundation/` | testing、structures、algorithms、network、os |
| 数据库与 Web | `web/` | database、jdbc、http、servlet、review |
| Spring 企业开发 | `spring/` | boot、config、validation、layers、transactions、logging、security、review |
| 中间件与分布式 | `middleware/` | cache、redis、messaging、search、rpc、review |
| Java 高级 | `advanced/` | concurrency、jvm、modules、review |
| 微服务与云原生 | `cloud/` | health、postgres、metrics、tracing、resilience；[deploy](cloud/deploy/README.md)、[review](cloud/review/README.md) 使用 Node 22 |
| CI 工程练习 | `ci/` | gates、deps（Node 22，不是 Maven 模块） |

每项练习仍保留 README、starter 和 solution；Java 的标准 src/main/java、src/test/java 和包名不变。RPC、模块化等练习原有的 contract 子模块也保留。

## 运行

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
