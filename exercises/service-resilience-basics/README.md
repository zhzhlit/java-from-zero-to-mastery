# 下游调用保护练习

Java 21 HttpClient、现有 BOM 管理的 Jackson、JUnit 5，以及模块父 POM 固定的 Resilience4j CircuitBreaker 2.4.0。只引入熔断核心模块，不引入 Spring Starter/AOP，不升级 Boot。独立于前章的 tracing 服务，不替换其自动观测客户端，不依赖 Docker 或外部服务。

## 任务

starter 已提供真实 HTTP 调用、共享预算、响应解析、中断与资源关闭骨架。补全 BoundedCourseClient.shouldRetry：只有 503 且未达到最大应用层尝试次数时才重试，再移除 BoundedCourseClientTest 的 @Disabled。不改动总预算的创建位置，不把 404、500 或超时改成成功。

进入下一章时，再补全 BulkheadCourseClient.find 的非阻塞准入、局部拒绝和 finally 归还名额，启用 BulkheadCourseClientTest。先完成前章重试条件，不能只启用新测试而保留错误的底层策略。

最后将 CircuitBreakingCourseClient.find 接入传入 CircuitBreaker 的 executeCallable，并保持 IOException、InterruptedException 和运行时拒绝的原始类型，启用 CircuitBreakingCourseClientTest。CatalogCircuitBreakers 已提供教学配置，不手写状态机，不手动强制测试状态。

solution 默认运行 35 项测试：11 项预算/重试、11 项并发隔离、13 项熔断；starter 对应的 35 项测试默认禁用，但必须可编译：

```bash
mvn -B -pl exercises/service-resilience-basics/starter,exercises/service-resilience-basics/solution -am clean verify
```

测试使用本机随机端口的真实 HttpServer；先预热连接，响应体阻塞通过 CountDownLatch 控制，不使用固定 sleep 模拟“已完成”。预算/重试测试覆盖成功、503 恢复、404、500、重试上限、退避预算不足、响应体预算超时及客户端复用、单次尝试超时、中断、参数校验、非法 JSON/课程。并发测试覆盖满额拒绝、容量为 2、重试期间持有名额、各种退出路径归还、已中断调用不占用或增发名额，以及不同实例独立计数。测试关闭客户端、服务器和执行器。

熔断测试使用库的真实状态机与可控 Clock，覆盖逻辑调用计数、开路拒绝、冷却边界、半开成功/失败、单探测限制、忽略异常及实例隔离，不使用固定 sleep，也不调用强制状态转换 API。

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

同一套运行时依赖还可运行真实时钟的熔断示例：

```bash
java -cp 'exercises/service-resilience-basics/solution/target/classes:exercises/service-resilience-basics/solution/target/dependency/*' io.github.javamastery.exercises.serviceresilience.CircuitBreakerDemo
```

示例先产生两次逻辑调用失败，核对开路和本地拒绝，再用定时任务在 5 秒冷却后发起恢复探测，核对 CLOSED。预期输出 `opened=true, rejected=true, recovered=true, course=Circuit breaker basics`；所有本次服务器、定时器和执行器都会关闭。运行时未配置 SLF4J provider 时，库可能输出无日志实现的提示，不影响这些断言。

## 策略

- 一次 find 创建一次 System.nanoTime 总预算，所有响应等待与重试退避共用；复用客户端不复用上一次调用的 deadline。
- 每次完整响应的等待上限为 min(剩余总预算, 剩余单次尝试预算)。sendAsync 与 ofString 的 future 完成后才读取完整响应体；超时或中断取消该 future。
- maxAttempts 包含首次请求，允许 1 到 5；单次超时与调用预算大于 0 且不超过 30 秒；固定退避为 0 到 30 秒。示例数值不是生产配置建议。
- 仅对只读 GET 的 HTTP 503 做应用层重试。不跟随重定向，不重试 404、500、网络异常、超时、解析错误或中断。404 返回 Optional.empty，其余未处理状态保留为 HttpStatusException。
- 总预算不足以容纳完整退避时，直接返回 BudgetExceededException；不睡满退避后继续发送，也不重置预算。每次实际重试前再次检查预算和中断。
- BoundedCourseClient 自身不做并发隔离或熔断，由包装器分别负责。固定退避没有 jitter 或 Retry-After，不应直接套用到写操作、多层重试或大规模生产流量。

## 并发隔离

BulkheadCourseClient 用每实例 Semaphore 管理 1 到 32 个名额，tryAcquire 不等待队列。只有成功取得名额的调用才进入 finally 归还；拒绝路径不释放名额，也不访问下游。预先已中断的调用直接传播 InterruptedException。

名额覆盖整个 delegate.find，包括完整响应等待、解析、重试和退避。成功、404、HTTP/解析错误、预算不足、非法调用参数及中断都结束本次逻辑调用并归还名额。本地 BulkheadFullException 不等于下游 HTTP 503，不自动重试或伪造默认课程。

隔离器不拥有传入客户端，不提供 close；由创建者统一关闭 BoundedCourseClient。需要共同保护的调用方应复用同一隔离器实例，不能每次创建新的包装器，也不能绕过它直接调用底层客户端。不同包装器没有全局共享计数。

这是逻辑调用并发上限，不是请求速率限制、线程数限制或严格连接数上限。超时/中断后，远端或底层取消清理仍可能继续，归还名额不证明远端已经停止。并发包装器没有等待队列、FIFO 公平承诺或动态调容，熔断由外层负责。

## 熔断与恢复

组合顺序为 CircuitBreakingCourseClient → BulkheadCourseClient → BoundedCourseClient。熔断器统计一次逻辑调用最终结果，而不是把每次 HTTP 重试都独立计入失败率。

教学配置是最近 2 次有效调用的计数窗口、最少 2 次、失败率达到 100% 开路；冷却 5 秒后由下一次请求触发半开，只允许 1 个探测。探测成功关闭，失败重新开路；不是冷却时间一到就认定服务恢复。没有启用后台自动半开监视器。

404 是 Optional.empty 正常结果；BulkheadFullException、整次预算不足 BudgetExceededException、调用者中断和非法参数被忽略，既不计失败也不计成功。单次尝试超时、500/503 最终失败、网络和解析错误按异常计失败。该分类是教学策略，生产必须按依赖和信号重新评估。

开路抛出 CallNotPermittedException，不发送 HTTP，不伪造 Optional.empty，也不自动重试；它与本地并发拒绝及下游 503 不是同一个状态。被忽略的半开尝试会归还探测许可，后续合法调用仍能探测。

状态属于传入的 CircuitBreaker 对象，不是按名字自动跨进程共享。包装器不拥有下游客户端；熔断也不取消已有调用、不修复下游、不保证一次成功探测代表全面恢复。本章仅验证失败率策略，未验证慢调用策略或持久化/分布式状态。

## 保证范围

预算约束的是客户端对 HTTP 完整响应的等待和退避，不是 JVM 硬实时保证；线程调度、JSON 解码和资源关闭不能被这个计时器强制中止。解析后会再次核对预算，但不承诺 CPU 计算在期限内被抢占。

取消 future 是对 JDK HTTP 实现的尽力取消，不证明远端已停止，更不代表业务回滚。InterruptedException 向调用方传播，由调用方决定恢复中断标记或向上抛出。应用层重试次数也不是底层连接或 TCP 发送次数。

下游 URI 来自可信部署配置，响应仅用于小型教学数据，没有实现响应体大小限制、认证或 TLS 策略。JDK 客户端不会自动获得前章 Boot RestClient 的追踪配置；本章不验证跨重试 span 或 deadline 跨服务传播。

课程见 [超时预算与受控重试](../../docs/zh-CN/guide/08-microservices-cloud-native/12-timeout-retry-budget.md)。

后续见 [并发隔离与快速失败](../../docs/zh-CN/guide/08-microservices-cloud-native/13-bulkhead-fail-fast.md)。

再学习 [熔断与半开恢复](../../docs/zh-CN/guide/08-microservices-cloud-native/14-circuit-breaker-recovery.md)。
