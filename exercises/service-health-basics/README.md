# 健康检查与就绪状态练习

使用项目既有 Spring Boot 3.3 基线，新增由 Boot BOM 管理的 spring-boot-starter-actuator。通过框架可用性事件和健康分组暴露探针，不手写健康聚合器或 HTTP 状态映射。

## 任务与验证

starter 已提供应用、只读课程入口及探针配置；补全 TrafficReadiness.refuseTraffic 和 acceptTraffic，再移除 ServiceHealthTest 的 `@Disabled`。solution 启用全部 6 项测试。

```bash
mvn -B -pl exercises/service-health-basics/starter -am test
mvn -B -pl exercises/service-health-basics/solution -am verify
mvn -B -pl exercises/service-health-basics/solution -am package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
java -cp 'exercises/service-health-basics/solution/target/classes:exercises/service-health-basics/solution/target/dependency/*' io.github.javamastery.exercises.servicehealth.ServiceHealthApplication --server.port=18080
```

Windows 将 classpath 分隔符改为 `;` 并使用适合当前终端的引号。服务仅绑定 127.0.0.1；18080 被占用时选择其他空闲端口。停止服务使用启动终端的 Ctrl+C。

另一终端查询：

```bash
curl -i http://127.0.0.1:18080/actuator/health/liveness
curl -i http://127.0.0.1:18080/actuator/health/readiness
curl -i http://127.0.0.1:18080/api/courses
```

## 状态与边界

| 内部状态 | 对应探针 HTTP | 含义 |
| --- | --- | --- |
| LivenessState.CORRECT | liveness：200 / UP | 应用内部存活状态正常 |
| LivenessState.BROKEN | liveness：503 / DOWN | 内部存活状态异常 |
| ReadinessState.ACCEPTING_TRAFFIC | readiness：200 / UP | 应用报告可接收流量 |
| ReadinessState.REFUSING_TRAFFIC | readiness：503 / OUT_OF_SERVICE | 应用报告暂不接收流量 |

TrafficReadiness 通过 AvailabilityChangeEvent 发布就绪状态，不直接修改健康 JSON，也不改变 liveness。它是应用内部协作者，没有公开的 HTTP 状态切换接口；测试才直接发布 BROKEN 存活事件。

探针报告不是请求过滤器。即使 readiness 报 503，直接访问本例 `/api/courses` 仍可能得到 200；真正摘流需要调用方或编排平台遵守探针结果。本例没有负载均衡器，不承诺切换状态后现有连接立即断开或在途请求被取消。两个分组独立，readiness UP 也不能替代 liveness 检查。

## 暴露与测试

配置显式启用 probes，两个分组分别只包含 livenessState、readinessState，与业务共用服务器端口。HTTP 仅暴露 health，不显示 components/details；不开放 env、beans、heapdump、metrics、configprops 或 shutdown。根 `/actuator/health` 是聚合入口，不应直接当作存活或就绪分组的同义词。

6 项测试启动真实嵌入式服务器并使用随机端口，覆盖启动状态、拒绝流量时的存活/业务请求、重复切换与恢复、独立分组、隐藏详情和未暴露端点。每项测试结束后恢复内部可用性状态，不靠 sleep 等待状态变化，也不通过删除测试或改写固定 JSON 掩盖框架行为。

本例没有引入 Spring Security；本地绑定和最小暴露不等于生产鉴权方案。部署前需要网络访问控制、安全评审及合适的探针超时/阈值。不把数据库、缓存等共享外部依赖直接加入 liveness，避免把外部故障误判为本应用需要反复重启；是否加入 readiness 需结合降级及依赖范围评估。

本章不提供 Kubernetes 部署、真实外部依赖检查、自动重启、优雅停机或生产 SLA。下一步再展开优雅停机与在途请求。

- [Spring Boot 3.3 探针与健康分组](https://docs.spring.io/spring-boot/3.3/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes)
