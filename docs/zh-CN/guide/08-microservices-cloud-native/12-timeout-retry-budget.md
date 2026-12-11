# 超时预算与受控重试

## 本章目标

承接 [链路追踪与上下文传播](./11-trace-context-propagation.md)，为下游只读调用定义“最多等多久、哪些结果可重试、最多尝试几次”。新增 [service-resilience-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-resilience-basics) starter/solution。

这是独立的 Java 21 HTTP 客户端练习，不改动前章的 tracing 服务，不依赖 Docker。JSON 使用现有 BOM 管理的 Jackson 解析，不手写 JSON 字符串拆分。

## 总预算不是每次超时相加

假设一次逻辑调用总预算为 500 毫秒，每次尝试上限为 300 毫秒。第一次调用、第二次调用和两者之间的退避都消耗同一份 500 毫秒预算，不能每次失败后重新获得 500 毫秒。

```text
本次调用开始
  -> 第一次完整响应等待
  -> 503：检查次数与剩余预算
  -> 退避
  -> 第二次完整响应等待
  -> 返回结果或终止
```

maxAttempts 包含第一次请求，而不是“首次请求之外还能重试几次”。本例范围为 1 到 5。总预算与单次尝试超时范围为大于 0、至多 30 秒；退避允许 0 到 30 秒，仅用于教学。

System.nanoTime 用于计算经过时间，不受系统日历时间调整影响。预算在每次 find 内创建，不能在可复用客户端的构造器内创建；否则客户端空闲后，后面的新请求可能一开始就过期。

## 等待完整响应，而不只等响应头

客户端调用 sendAsync 配合 BodyHandlers.ofString，再对完整响应 future 使用带超时的 get。等待上限由剩余总预算和剩余单次尝试预算共同决定，发送准备时间也会扣除。

收到 200 响应头并不等于响应体已经读完。测试让服务端发出响应头后等待 latch，验证完整响应仍受预算限制。超时后取消当前 future，调用方无需继续等待完整正文；不能只给响应头阶段加计时后宣称整次读取有界。

这里约束客户端等待，不保证线程调度、JSON CPU 解码或 close 是硬实时操作。解析前后检查预算，也不能强行抢占正在进行的 CPU 工作。

参考 [Java 21 HttpClient](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html) 与 [CompletableFuture](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CompletableFuture.html)。取消是尽力行为，不证明远端已经停止，也不代表服务端事务已回滚。

## 白名单重试

| 结果 | 本例行为 |
| --- | --- |
| 200 且课程合法 | 返回课程 |
| 404 | Optional.empty，不重试 |
| 503 且次数、预算允许 | 固定退避后再次 GET |
| 其他 HTTP 状态，包括 500 | 保留状态异常，不重试 |
| 预算或单次尝试超时 | 取消当前 future，不重试 |
| 网络异常、JSON/课程错误 | 向上抛出，不重试 |
| 中断 | 取消当前 future，传播 InterruptedException |

503 不保证下一次成功。达到次数限制时仍返回 503 对应异常，不伪造默认课程；如果剩余预算连完整退避都容纳不了，则提前返回预算不足，不在新一轮偷偷重置 deadline。

只有 GET 接口，没有为 POST 或业务写操作提供重试 API。对写操作应用重试前，需要独立确认服务端幂等与结果不确定性，不能因为客户端超时就认定“没有执行”。应用层次数也不等于 TCP 层实际发送次数。

## 练习与验证

starter 提供预算和调用骨架，shouldRetry 暂不允许重试。补全 503 白名单和最大次数条件后，启用测试。不要把 retry 条件扩成所有 IOException，也不要删除 404、超时或中断断言。

```bash
mvn -B -pl exercises/service-resilience-basics/starter,exercises/service-resilience-basics/solution -am clean verify
```

本章的 11 项真实 HTTP 测试验证成功、503 恢复、非重试状态、次数上限、退避预算不足、响应体等待预算、单次尝试上限、中断及非法输入/响应。总预算超时后，还会复用同一客户端发起新调用，确认新预算有效；模块另有下一章的 11 项并发隔离测试。

服务绑定随机回环端口，测试用 latch 控制响应体状态，不靠固定 sleep 判断请求成功。客户端、服务端和执行器均按所有权关闭。可运行的本机 503 后恢复示例见模块 README。

## 边界与下一步

本章没有 jitter、Retry-After、熔断、多层重试协调或生产流量保护；并发隔离见下一章。固定退避可能让大量客户端同时再次请求下游，不能把此练习当成生产 SDK。

下游地址来自可信配置；未实现认证、响应大小限制或跨信任边界策略。没有替换前章 Boot 的自动观测客户端，也未实现 HTTP 跨服务预算传播或跨重试追踪。

复习：为什么必须区分调用预算和单次尝试超时？为什么 503 也要检查剩余预算？为什么取消不等于回滚？为什么同一个客户端可以复用，但不能复用上次调用的 deadline？

下一步学习 [并发隔离与快速失败](./13-bulkhead-fail-fast.md)。
