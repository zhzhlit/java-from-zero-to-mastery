# 超时预算、重试与并发隔离练习

Java 21 HttpClient、现有 BOM 管理的 Jackson，以及 JUnit 5。独立于前章的 tracing 服务，不替换其自动观测客户端，不依赖 Docker 或外部服务。

## 任务

starter 已提供真实 HTTP 调用、共享预算、响应解析、中断与资源关闭骨架。补全 BoundedCourseClient.shouldRetry：只有 503 且未达到最大应用层尝试次数时才重试，再移除 BoundedCourseClientTest 的 @Disabled。不改动总预算的创建位置，不把 404、500 或超时改成成功。

进入下一章时，再补全 BulkheadCourseClient.find 的非阻塞准入、局部拒绝和 finally 归还名额，启用 BulkheadCourseClientTest。先完成前章重试条件，不能只启用新测试而保留错误的底层策略。

solution 默认运行 22 项测试：11 项预算/重试、11 项并发隔离；starter 对应的 22 项测试默认禁用，但必须可编译：

```bash
mvn -B -pl exercises/service-resilience-basics/starter,exercises/service-resilience-basics/solution -am clean verify
```

测试使用本机随机端口的真实 HttpServer；先预热连接，响应体阻塞通过 CountDownLatch 控制，不使用固定 sleep 模拟“已完成”。预算/重试测试覆盖成功、503 恢复、404、500、重试上限、退避预算不足、响应体预算超时及客户端复用、单次尝试超时、中断、参数校验、非法 JSON/课程。并发测试覆盖满额拒绝、容量为 2、重试期间持有名额、各种退出路径归还、已中断调用不占用或增发名额，以及不同实例独立计数。测试关闭客户端、服务器和执行器。

## 运行示例

```bash
mvn -B -pl exercises/service-resilience-basics/solution -am package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
java -cp 'exercises/service-resilience-basics/solution/target/classes:exercises/service-resilience-basics/solution/target/dependency/*' io.github.javamastery.exercises.serviceresilience.ResilienceDemo
```

示例自己启动随机回环端口服务，第一次返回 503，第二次返回课程，预期输出：

```text
course=Retry budget basics, attempts=2
```

运行结束后自动关闭所有本次资源，不留下后台服务。同一套运行时依赖还可运行并发示例：

```bash
java -cp 'exercises/service-resilience-basics/solution/target/classes:exercises/service-resilience-basics/solution/target/dependency/*' io.github.javamastery.exercises.serviceresilience.BulkheadDemo
```

预期输出 `rejected=true, recovered=true, course=Bulkhead basics`。第一个调用被 latch 挡在响应体阶段，第二个本地拒绝；释放第一个后，再次调用成功，不靠固定 sleep 假定并发已经发生。

## 策略

- 一次 find 创建一次 System.nanoTime 总预算，所有响应等待与重试退避共用；复用客户端不复用上一次调用的 deadline。
- 每次完整响应的等待上限为 min(剩余总预算, 剩余单次尝试预算)。sendAsync 与 ofString 的 future 完成后才读取完整响应体；超时或中断取消该 future。
- maxAttempts 包含首次请求，允许 1 到 5；单次超时与调用预算大于 0 且不超过 30 秒；固定退避为 0 到 30 秒。示例数值不是生产配置建议。
- 仅对只读 GET 的 HTTP 503 做应用层重试。不跟随重定向，不重试 404、500、网络异常、超时、解析错误或中断。404 返回 Optional.empty，其余未处理状态保留为 HttpStatusException。
- 总预算不足以容纳完整退避时，直接返回 BudgetExceededException；不睡满退避后继续发送，也不重置预算。每次实际重试前再次检查预算和中断。
- BoundedCourseClient 自身不做并发隔离；下节包装器单独负责准入。固定退避没有 jitter、Retry-After 或熔断，不应直接套用到写操作、多层重试或大规模生产流量。

## 并发隔离

BulkheadCourseClient 用每实例 Semaphore 管理 1 到 32 个名额，tryAcquire 不等待队列。只有成功取得名额的调用才进入 finally 归还；拒绝路径不释放名额，也不访问下游。预先已中断的调用直接传播 InterruptedException。

名额覆盖整个 delegate.find，包括完整响应等待、解析、重试和退避。成功、404、HTTP/解析错误、预算不足、非法调用参数及中断都结束本次逻辑调用并归还名额。本地 BulkheadFullException 不等于下游 HTTP 503，不自动重试或伪造默认课程。

隔离器不拥有传入客户端，不提供 close；由创建者统一关闭 BoundedCourseClient。需要共同保护的调用方应复用同一隔离器实例，不能每次创建新的包装器，也不能绕过它直接调用底层客户端。不同包装器没有全局共享计数。

这是逻辑调用并发上限，不是请求速率限制、线程数限制或严格连接数上限。超时/中断后，远端或底层取消清理仍可能继续，归还名额不证明远端已经停止。没有等待队列、FIFO 公平承诺、熔断或动态调容。

## 保证范围

预算约束的是客户端对 HTTP 完整响应的等待和退避，不是 JVM 硬实时保证；线程调度、JSON 解码和资源关闭不能被这个计时器强制中止。解析后会再次核对预算，但不承诺 CPU 计算在期限内被抢占。

取消 future 是对 JDK HTTP 实现的尽力取消，不证明远端已停止，更不代表业务回滚。InterruptedException 向调用方传播，由调用方决定恢复中断标记或向上抛出。应用层重试次数也不是底层连接或 TCP 发送次数。

下游 URI 来自可信部署配置，响应仅用于小型教学数据，没有实现响应体大小限制、认证或 TLS 策略。JDK 客户端不会自动获得前章 Boot RestClient 的追踪配置；本章不验证跨重试 span 或 deadline 跨服务传播。

课程见 [超时预算与受控重试](../../docs/zh-CN/guide/08-microservices-cloud-native/12-timeout-retry-budget.md)。

后续见 [并发隔离与快速失败](../../docs/zh-CN/guide/08-microservices-cloud-native/13-bulkhead-fail-fast.md)。
