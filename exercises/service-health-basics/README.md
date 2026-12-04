# 健康检查与优雅停机练习

使用项目既有 Spring Boot 3.3 基线，新增由 Boot BOM 管理的 spring-boot-starter-actuator。通过框架可用性事件和健康分组暴露探针，不手写健康聚合器或 HTTP 状态映射。

## 任务与验证

starter 已提供应用、只读课程入口及探针配置；补全 TrafficReadiness 的两个方法，再配置优雅停机与每阶段 5 秒的等待预算。10 项测试在两个测试类上分别 `@Disabled`，完成后移除对应标记。solution 启用全部测试，其中探针 6 项、优雅停机 4 项。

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

探针部分不提供 Kubernetes 部署、真实外部依赖检查、自动重启或生产 SLA。就绪信号与真正关闭的区别见下方优雅停机练习。

- [Spring Boot 3.3 探针与健康分组](https://docs.spring.io/spring-boot/3.3/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes)

## 优雅停机与在途请求

solution 使用既有 Spring Boot/Tomcat 机制，不添加关闭引擎：

```yaml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 5s
```

starter 保留上一章配置；先添加这两项，再启用 GracefulShutdownTest。普通启动方式与前面相同，Ctrl+C 通常通过正常 JVM 关闭流程退出；部署工具应向已确认的进程发送正常终止信号，不使用强制杀死模拟优雅停机。

4 项测试用随机端口启动真实 Tomcat，控制请求已进入处理器后才关闭上下文：空闲关闭、等待在途请求完成、关闭期间新连接不能完成业务访问、等待窗口耗尽。测试通过 latch 协调，使用已有 starter-test 中的 Awaitility 有界观察网络状态，不靠固定 sleep。

`/test/inflight` 和控制 gate 只存在于测试源码，在应用扫描包之外，由测试显式注册，不进入发布 JAR。普通服务没有公开的慢请求或关闭开关。正常关闭发布 REFUSING_TRAFFIC 后，服务器逐步停止接收新请求；Tomcat 可以在网络层拒绝连接或使客户端超时，不保证新请求收到 HTTP 503。持久连接及其他 Web 服务器行为需单独验证。

正常用例明确放行请求并确认 HTTP 200 后关闭结束。超时用例将等待预算设为 1 秒，保留 gate，不把容器终止请求当作业务完成；进入处理器前后累计的演示计数不会自动回滚。测试结束始终释放 gate 并关闭自身 HTTP 客户端、执行器和上下文，不留下阻塞线程。超时场景可能出现连接已关闭的容器告警，测试仍验证真实状态而不是隐藏错误。

timeout-per-shutdown-phase 是每个生命周期阶段的等待预算，不是进程必须在 5 秒内退出的保证。客户端、后台任务、数据库事务、其他阶段及部署平台也可能有自己的时限；本章不提供这些资源的统一停止协议、请求重试去重或跨实例摘流传播保证。

- [Spring Boot 3.3 优雅停机](https://docs.spring.io/spring-boot/3.3/reference/web/graceful-shutdown.html)
