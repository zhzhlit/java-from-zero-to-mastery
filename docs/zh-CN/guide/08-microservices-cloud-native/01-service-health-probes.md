---
title: 健康检查与就绪状态
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-04"
---

# 健康检查与就绪状态

## 目标与入口

- 区分“进程仍在”“内部存活正常”与“可以接收流量”。
- 使用 Spring Boot 的可用性事件和 Actuator 分组，不复制框架实现。
- 用实际 HTTP 验证探针状态，同时约束暴露范围。

先完成 [Java 高级综合复盘](../07-java-advanced/09-advanced-basics-review.md)，并复习 [Spring Boot 基础](../05-enterprise-development/01-spring-boot-basics.md)。本章新增 service-health-basics，Actuator 使用项目现有 Boot BOM 版本，不升级其他模块。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/starter)：补全就绪状态切换，解释已有配置后启用 6 项测试。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/solution)：完整实现及随机端口 HTTP 集成测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics#readme)：运行命令、状态表与生产边界。

```bash
mvn -B -pl exercises/service-health-basics/starter -am test
mvn -B -pl exercises/service-health-basics/solution -am verify
```

## 存活与就绪回答不同问题

Liveness 表达应用内部是否正常存活；readiness 表达当前是否愿意接受流量。本例让两个分组分别读取框架的 livenessState 与 readinessState，不将它们合并成一个布尔值。

应用完成启动后，两者通常为 UP。发布 REFUSING_TRAFFIC 后，readiness 返回 503 / OUT_OF_SERVICE，liveness 仍可为 200 / UP；恢复 ACCEPTING_TRAFFIC 后就绪探针重新为 UP。测试中的 BROKEN 事件使 liveness 返回 503 / DOWN，但不会自动改写另一个分组。

根 `/actuator/health` 聚合可用的健康指标，其结果不能替代两个专门分组。外部数据库不可用也不等于应用内部必须重启；外部依赖是否影响 readiness，要考虑是否共享、能否降级以及全部实例同时摘流的后果。

## 发布状态，不手写响应

```java
AvailabilityChangeEvent.publish(context, ReadinessState.REFUSING_TRAFFIC);
AvailabilityChangeEvent.publish(context, ReadinessState.ACCEPTING_TRAFFIC);
```

TrafficReadiness 是内部组件，不提供公网“上下线开关”。应用自己的准备、维护或业务生命周期可以使用此协作者，但它不是生产运维控制面的完整设计。测试直接操纵状态，只为验证 HTTP 行为，不模拟完整部署流程。

## 最小探针配置

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never
      show-components: never
      probes:
        enabled: true
      group:
        liveness:
          include: livenessState
        readiness:
          include: readinessState
```

显式启用 probes，保证本地教学环境也能访问；业务和探针共用端口，避免把独立管理服务器可用误认为业务端口也正常。本例仅绑定回环地址，HTTP 仅暴露 health；没有开放堆转储、环境或关闭接口，也没有新增安全框架。部署公网前仍需鉴权与网络访问控制评审。

框架行为与外部依赖取舍见 [Spring Boot 3.3 官方探针说明](https://docs.spring.io/spring-boot/3.3/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes)。本项目验证沿用仓库的 Boot 3.3 基线，而不是把参考文档的最新版本升级到全仓库。

## 探针不会自动拒绝业务请求

本例测试先拒绝流量，再请求 readiness、liveness 和 `/api/courses`：就绪返回 503，另两个仍可成功。这证明状态报告与流量控制是两层职责；没有负载均衡器或编排器遵守该信号时，直接请求不必被阻止。

状态切换也不意味着在途请求已经结束，不能拿 readiness 变化冒充排空连接或优雅停机完成。进程退出、连接失败与健康端点返回 503 也是不同证据。

## 验证与复习

6 项测试通过随机端口发送真实 HTTP，覆盖正常状态、拒绝/恢复、重复事件、独立分组、隐藏详情与端点未暴露；每项结束后恢复状态。没有固定延时、真实 Kubernetes 集群或生产负载验证，不据此宣称服务已具备高可用部署能力。

1. readiness 为 UP 能否证明 liveness 也正常？
2. 为什么 readiness 报 503 后，直接请求业务接口仍可能成功？
3. 为什么不把共享缓存故障直接当作 liveness 失败？
4. 只隐藏 health 详情，是否已经完成了生产安全配置？
5. 如何区分“报告拒绝流量”与“在途请求已经结束”？

下一步进入[优雅停机与在途请求](./02-graceful-shutdown.md)，继续按[学习路线](../../roadmap/index.md)推进。
