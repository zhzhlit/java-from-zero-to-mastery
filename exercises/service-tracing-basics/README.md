# 链路追踪与上下文传播练习

Java 21、Spring Boot 3.3.7，新增 Boot BOM 管理的 micrometer-tracing-bridge-brave。不升级框架，不手写 traceparent 解析，不依赖 Docker、Zipkin、OTLP 或外部数据库。

## 任务

两个进程运行同一个 JAR：学习服务的 /api/learning/{id} 调用课程服务的 /api/catalog/{id}。成功响应保持课程 JSON，并通过 X-Trace-Id 展示当前追踪 ID；未找到课程仍返回 404。两个进程都具备这两个接口，仅用于教学，不是 Spring Cloud Gateway 或独立生产服务拆分。

starter 的 CatalogClient 使用未自动配置的 RestClient.builder()，因此业务可调用，但跨服务追踪断开。将它改为使用构造器注入的 RestClient.Builder，再移除 TracePropagationTest 上的 @Disabled。不要手动复制 traceparent，也不要直接复用上游 span ID。

solution 默认运行 6 项真实 HTTP 测试；starter 的 6 项测试默认禁用：

```bash
mvn -B -pl exercises/service-tracing-basics/starter,exercises/service-tracing-basics/solution -am clean verify
```

测试启动两个真实 Boot HTTP 服务，均绑定 127.0.0.1 随机端口。用仅在测试中注册的 Brave SpanHandler 收集完成的 sampled span，不替换实际追踪器。验证入口 server、出站 client、下游 server 的同 traceId、不同 spanId 和父子关系，而不是只比较响应头。

覆盖合法 W3C 上下文、无上下文新建根、非法格式/全零 trace ID、单请求线程复用后的上下文隔离、下游 404，以及 sampled=00 保留入口上下文但不收集 sampled span。测试关闭两个 Spring context 和 HTTP 客户端，轮询有界，不用固定 sleep。

## 手动运行

先执行 package，再分别在两个终端运行。端口占用时替换两个端口，并同步修改学习服务的下游地址。

```bash
mvn -B -pl exercises/service-tracing-basics/solution -am package
```

课程服务终端：

```bash
java -jar exercises/service-tracing-basics/solution/target/service-tracing-basics-solution-0.8.12-SNAPSHOT-exec.jar --server.port=18084 --spring.application.name=trace-catalog
```

学习服务终端：

```bash
java -jar exercises/service-tracing-basics/solution/target/service-tracing-basics-solution-0.8.12-SNAPSHOT-exec.jar --server.port=18083 --spring.application.name=trace-learning --learning.catalog.base-url=http://127.0.0.1:18084
```

等两个服务报告启动成功，在第三个终端执行：

```bash
curl -i -H 'traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01' http://127.0.0.1:18083/api/learning/1
curl -i http://127.0.0.1:18083/api/learning/1
curl -i -H 'traceparent: invalid' http://127.0.0.1:18083/api/learning/1
curl -i http://127.0.0.1:18083/api/learning/999
```

第一条返回课程 JSON 和指定的 X-Trace-Id；无上下文或非法上下文时生成新 ID；最后一条为 404。X-Trace-Id 只在本例成功响应中提供，不能单凭该响应头证明下游传播或 span 已采集。停止服务使用各启动终端的 Ctrl+C。

## 边界

- propagation.type=w3c；本例只演示同步 Servlet 与 Boot 自动配置的 RestClient，不演示异步任务、Reactor、线程池或消息上下文传播。
- 本地根采样概率为 1.0，便于教学；远端 sampled=00 的入口上下文仍可存在，但本例不收集对应 sampled span。没有采集到 span 不等于没有上下文或没有请求。
- traceId 标识整条链路，spanId 标识一次操作，parentId 连接上下游；X-Request-Id、认证身份和业务幂等键不能代替这些字段。
- 外部 traceparent 不可信，不用于鉴权、授权或业务去重。没有配置 baggage 字段，不向其放入令牌、用户数据或正文；本章未验证 baggage、tracestate、重复请求头或跨信任边界策略。
- 下游地址是受控部署配置，不从用户请求构造。客户端连接/读取超时均为 2 秒，非 404 的调用异常转换为 502 并保留 cause；不重试。超时不是整个业务请求的总 deadline。
- 只绑定本机，关闭所有 Actuator 端点；没有认证/TLS，不应直接公开。外部追踪采集、查询、脱敏、存储保留及生产采样策略均未实现。
- 没有 exporter 或采集后端。测试内存中的 span 证明的是本机 HTTP 链路关系，不证明 Zipkin/OTLP 投递成功。

课程见 [链路追踪与上下文传播](../../docs/zh-CN/guide/08-microservices-cloud-native/11-trace-context-propagation.md)。
