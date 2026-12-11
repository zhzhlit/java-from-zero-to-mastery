# 熔断与半开恢复

## 本章目标

承接 [并发隔离与快速失败](./13-bulkhead-fail-fast.md)，继续在 [service-resilience-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-resilience-basics) 中保护下游调用。使用 Resilience4j CircuitBreaker 2.4.0 的真实状态机，不自己实现并发状态切换；版本固定在模块父 POM，不引入 Spring Starter 或 AOP，不需要 Docker。

超时限制一次调用等待时间，并发隔离限制准入数量，熔断根据最近结果临时拒绝新的调用。三者职责不同，不能用“加了熔断”代替超时或并发边界。

## CLOSED、OPEN 与 HALF_OPEN

CatalogCircuitBreakers 提供教学配置：

| 设置 | 本例值 |
| --- | --- |
| 窗口 | 最近 2 次有效逻辑调用，COUNT_BASED |
| 最少有效调用数 | 2 |
| 失败率阈值 | 100% |
| 开路冷却 | 5 秒 |
| 半开探测名额 | 1 |
| 后台自动转半开 | 关闭，由后续请求触发 |

```text
CLOSED --足量样本达到失败阈值--> OPEN
OPEN --冷却后有新请求--> HALF_OPEN
HALF_OPEN --探测成功--> CLOSED
HALF_OPEN --探测失败--> OPEN
```

CLOSED 允许调用并记录结果；OPEN 在本地抛出 CallNotPermittedException，不访问下游。冷却后不是直接 CLOSED，而是下一次调用取得一个半开探测名额。探测进行时其他调用仍被拒绝，一次成功探测也不等于下游所有能力都已经恢复。

测试固定库版本的边界：恰好达到 5 秒时仍拒绝，超过该时刻的下一次调用触发 HALF_OPEN。测试推进库公开配置的 Clock，不修改系统时钟，不强制调用 transitionToHalfOpenState 等状态 API。HTTP 调用预算仍使用上一章的 System.nanoTime，与冷却时钟不是同一个用途。

参考 [Resilience4j CircuitBreaker](https://resilience4j.readme.io/docs/circuitbreaker)。这些阈值只为短小、确定的练习，不是生产建议。

## 先定义结果分类

组合顺序固定为：熔断 → 并发隔离 → 预算与重试 → HTTP。因此两次逻辑调用各尝试三次 HTTP，产生的是两个熔断失败结果，而不是六个。不同组合顺序会改变统计与准入语义，不应随意交换包装器。

| 结果 | 本例统计 |
| --- | --- |
| 成功课程或 404 对应的 Optional.empty | 成功结果 |
| 最终 500/503、网络错误、JSON 错误、单次尝试超时 | 失败结果 |
| 本地并发拒绝、整次预算不足、中断、非法参数 | 忽略，不计失败，也不计成功 |
| 开路时本地拒绝 | 不执行被保护调用，单独统计未获准次数 |

忽略不是“当作成功”。例如整次预算不足可能来自调用者给出的预算太小，不能不加分析就算作下游不可用；生产分类需要结合依赖和观测信号重新决定。本例未验证慢调用阈值策略。

被忽略的半开调用也不能永久耗尽唯一探测名额；库会归还该许可，允许后续合法调用探测。测试用非法参数触发这条路径，确认后续真实 HTTP 成功后可以关闭熔断。

## 练习与真实验证

starter 先完成前两章的重试与并发隔离，再将 CircuitBreakingCourseClient.find 接到传入熔断器的 executeCallable。保留 IOException、InterruptedException 以及 CallNotPermittedException 的原始语义，不能捕获所有错误后返回空课程。然后移除第三个测试类上的 @Disabled。

```bash
mvn -B -pl exercises/service-resilience-basics/starter,exercises/service-resilience-basics/solution -am clean verify
```

solution 共 35 项测试，其中本章新增 13 项，使用真实本机 HTTP、真实 Resilience4j、可控 Clock 与 latch：

- 最少样本及逻辑调用统计，开路拒绝不增加 HTTP 请求或失败数。
- 冷却边界、成功探测关闭、失败探测重新开路、半开只允许一个在途探测。
- 404 成功语义，本地并发拒绝、预算不足、中断和非法参数的忽略语义。
- 被忽略的半开调用不会泄漏探测许可，不同熔断器状态独立。
- 500 与非法 JSON 确实计为失败，原始错误类型没有被吞掉。

starter 对应的 35 项测试默认禁用，但需要编译成功。测试不依赖固定 sleep，也不 mock 熔断器。模块 README 的 CircuitBreakerDemo 使用真实时钟，在冷却后由定时任务发起探测，并实际核对恢复状态；示例结束后关闭定时器、服务器、执行器和底层 HTTP 客户端。

## 边界与下一步

状态由复用的 CircuitBreaker 对象持有。每次新建对象会丢掉历史，名称相同也不意味着共享状态；本章没有注册中心、跨进程协调、状态持久化或人工运维开关。

熔断不终止已有请求、不代替业务幂等、不修复下游，也不承诺远端工作已随客户端取消。不要自动重试 CallNotPermittedException 或用伪造成功响应掩盖 OPEN。本例没有接入生产指标、告警或跨重试 tracing。

下一步按 [学习路线](../../roadmap/index.md)进入 CI 分层验证与构建门禁。
