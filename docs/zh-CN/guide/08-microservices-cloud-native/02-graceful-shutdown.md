---
title: 优雅停机与在途请求
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-04"
---

# 优雅停机与在途请求

## 目标与入口

- 区分就绪信号、停止接收请求和已接受请求完成。
- 使用框架的关闭机制及每阶段预算，不重写线程或容器生命周期。
- 验证正常排空和等待耗尽，避免把关闭成功当作业务完成或回滚。

先完成[健康检查与就绪状态](./01-service-health-probes.md)。本章继续扩展 service-health-basics，不新增依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/starter)：在已有 application.yml 中配置优雅停机，再启用 GracefulShutdownTest。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/solution)：完整配置和 4 项新增集成测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics#readme)：启动命令和资源所有权边界。

```bash
mvn -B -pl exercises/service-health-basics/starter -am test
mvn -B -pl exercises/service-health-basics/solution -am verify
```

模块共 10 项测试；starter 两个测试类分别禁用。无需给业务服务增加慢请求或公开关闭接口。

## 不把配置写成总退出时限

```yaml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 5s
```

这两项配置让现有容器参与正常上下文关闭，为生命周期阶段提供等待窗口。5 秒属于每阶段预算，不代表整个 JVM 关闭、全部后台任务或所有外部资源必须在 5 秒内完成。不要把它当作数据库事务超时或业务取消协议。

本例沿用项目的 Boot 3.3 基线与内嵌 Tomcat。实现及服务器差异见 [Spring Boot 优雅停机说明](https://docs.spring.io/spring-boot/3.3/reference/web/graceful-shutdown.html)，不是一次全仓依赖升级。

## 观察关闭的不同阶段

前章说明 readiness 拒绝流量本身不会拦截直接业务请求。本章真正关闭上下文时，框架发布拒绝流量信号，容器进入关闭流程，并给已经接受的请求完成机会。

测试在处理器已进入后用 gate 保持请求；另一个线程关闭上下文。确认拒绝流量事件已经出现后，关闭操作仍在等待。释放 gate，原请求得到 200，随后上下文关闭结束。这里控制先后关系，不用随机负载或固定 sleep 推测“刚好有在途请求”。

关闭流程也不是一个瞬时、跨系统的原子动作。就绪事件出现不等于所有代理已经摘流，也不证明 HTTP 连接已经全部排空；实际部署还需验证负载均衡器和平台的传播时序。

## 新连接不一定收到 503

测试使用新的 HTTP 客户端，避免复用关闭前已接受的连接，并有界观察新请求无法完成。对于本例 Tomcat，可能是连接失败或请求超时，不要求返回一个固定的 503 响应；不能把未连上服务器解读为收到了 HTTP 错误码。

已有连接、HTTP 客户端连接池和不同服务器可能改变观察结果。本章不把一次本地测试提升为所有代理、连接类型和生产流量的统一保证。

## 等待耗尽不等于任务成功

超时用例用 1 秒预算关闭服务器，但不主动释放业务 gate。关闭结束后，测试仍要求业务完成标记为 false，并验证进入处理器时发生的演示计数没有自动撤销。

这不是数据库回滚实验；它只说明“已关闭”不能证明某项业务成功，也不能证明此前没有副作用。真实外部调用的超时、取消、幂等、重试及事务边界仍需业务自己设计。客户端最终收到失败或丢失响应时尤其不能无条件重试。

测试清理阶段总会释放 gate，处理器在中断时保留中断标记并返回失败，客户端、执行器和上下文都由创建者关闭。测试端点只在 src/test 中显式注册，正式服务不包含该端点。

## 信号与复习

运行模块 README 中的独立服务，再使用启动终端 Ctrl+C 正常退出。部署时针对已确认的自身进程发送正常终止信号；IDE 的停止按钮是否发出适当信号需核实。强制杀死进程不能用来证明优雅停机完成。

4 项新增测试覆盖空闲关闭、在途完成、新连接不可用和预算耗尽。本章不提供 Kubernetes 摘流、重启策略、跨实例去重或后台任务的通用停止器。

1. 拒绝流量事件与容器停止接收请求为什么不是同一个证据？
2. 新连接失败为何不能写成“服务器返回了 503”？
3. 每阶段 5 秒为什么不等于 JVM 最多 5 秒退出？
4. 关闭完成后，能否推断业务已提交或已回滚？
5. 测试为什么必须最终释放受控请求？

下一步进入[可执行 JAR 与外部化配置](./03-executable-jar-config.md)，再按[学习路线](../../roadmap/index.md)展开容器化与部署。
