# 链路追踪与上下文传播

## 本章目标

承接 [Prometheus 告警规则与验证](./10-prometheus-alert-rules.md)，从“发生了多少次、是否需要告警”进入“这次 HTTP 请求经过了哪些操作”。

新增 [service-tracing-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-tracing-basics) 的 starter/solution。使用 Java 21、现有 Spring Boot BOM 和 Micrometer Tracing/Brave，不手写协议解析，也不需要 Docker 或追踪采集后端。

## Trace 与 Span

一次调用由三个不同的 span 表达：

```text
调用方 traceparent
  -> 学习服务 SERVER span
       -> 学习服务 CLIENT span
            -> 课程服务 SERVER span
```

traceId 在同一条链路中保持一致；每次操作有不同的 spanId；子操作的 parentId 指向父操作。入口合法上下文中的 parent span ID 是入口 SERVER span 的父节点，而不是入口服务应复用的 spanId。

这些 ID 用于诊断，不是登录凭证、授权依据、业务订单号或幂等键。前面日志课程中的 X-Request-Id 可以关联单次请求，但手工生成请求 ID 并不自动建立跨服务父子关系。

## 让框架传播上下文

依赖 spring-boot-starter-actuator 和 micrometer-tracing-bridge-brave，沿用 Boot 管理版本。application.yml 显式选择 W3C 传播，并将本地根采样概率设为 1.0，便于观察。

CatalogClient 必须使用 Boot 注入的 RestClient.Builder：

```java
client = builder.baseUrl(baseUrl).requestFactory(factory).build();
```

这个 builder 已关联 ObservationRegistry。出站 HTTP 操作创建 CLIENT span，将上下文注入 traceparent，下游 Servlet 观测再提取上下文并创建 SERVER span。

直接调用 RestClient.create() 或新建未配置的 RestClient.builder()，业务 HTTP 可能完全正常，但不具备这里的自动传播配置。starter 刻意保留了后一种写法；先修正 builder 来源，再移除测试的 @Disabled，而不是复制请求头让断言表面通过。

参考 [Spring Boot 3.3 追踪与客户端自动传播](https://docs.spring.io/spring-boot/3.3/reference/actuator/tracing.html)。本项目固定 3.3.7，不随在线文档升级框架。

## 输入、采样与失败

W3C traceparent 示例：

```text
00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
```

它包含版本、trace ID、parent ID 和标志。本例让库处理合法性；格式错误或全零 trace ID 不继续使用原上下文，也不会因此使业务请求失败，而是创建新 trace。

采样与传播不是同一件事。sampled=00 的合法入口仍保留 trace ID，但本例的采样 span 收集器不会收到相应完成记录；X-Trace-Id 存在不能证明已经采样、导出或送达后端。100% 本地根采样只用于练习，不是生产流量建议。

课程不存在时，下游和入口都保留 404，三个 sampled span 仍结束；不能把失败响应改成 200 来制造“成功链路”。客户端有连接/读取超时，不重试；其他调用异常转换为 502 并保留原因。该超时不是全链路 deadline。

## 用真实 HTTP 验证关系

```bash
mvn -B -pl exercises/service-tracing-basics/starter,exercises/service-tracing-basics/solution -am clean verify
```

solution 的 6 项测试启动两个实际 Boot HTTP 服务，不 mock HTTP 客户端，不替换 Brave 追踪器。测试专用 SpanHandler 收集已完成的 sampled span，并核对：

- 合法入口上下文的 trace ID、入口父节点以及三段 span 的父子关系。
- 没有上下文时创建新的根 trace。
- 非法格式和全零 trace ID 被库拒绝，新建正常 trace。
- 连续请求不继承上次父节点；两个服务各使用一个请求线程，覆盖线程复用。
- 404 仍结束完整链路，之后正常请求可以建立新链路。
- sampled=00 的入口保留上下文，但不产生本例收集的 sampled span。

测试使用随机回环端口，有界等待 span 完成，并关闭 HTTP 客户端和两个 Spring context。starter 的相同 6 项测试默认禁用，编译和打包仍必须成功。手动双进程启动与 curl 命令见模块 README。

## 边界与下一步

同一 JAR 在两个进程中提供学习和课程接口，是验证网络传播的教学最小模型，不是生产网关或完整服务拆分。X-Trace-Id 仅为成功响应的诊断字段；父子关系要靠真实完成的 span 验证，不能只看两个响应头相同。

本例关闭 Actuator 端点，不配置 exporter、baggage 或采集后端，不包含异步传播、消息追踪、TLS、认证和跨信任边界过滤。配置的下游 URL 必须来自可信部署配置，不从用户输入拼接；traceparent 本身仍来自不可信调用方，不能用于安全或业务决策。

复习：为什么同一个 traceId 不意味着同一个 spanId？为什么独立创建 RestClient 会断开追踪？为什么未采样不等于没有上下文？为什么请求线程复用需要验证作用域清理？

下一步学习 [超时预算与受控重试](./12-timeout-retry-budget.md)。
