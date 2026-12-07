# 服务指标与低基数标签

## 本章目标

在[镜像归档交付](./07-image-delivery.md)之后，为运行中的服务提供可检查的指标。继续使用已有 Actuator/Micrometer，新增 service-metrics-basics，不改变之前只暴露 health 的服务。

[模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-metrics-basics#readme)提供运行、端口和练习命令。starter 完成 CourseCatalog.find 的计时后，启用 12 项测试；solution 给出完整实现。

## 指标不是日志或健康状态

health 回答此刻是否存活/就绪，指标描述一段运行过程中的次数和耗时；日志提供具体事件。一个 UP 状态不能说明 HTTP 错误率或业务耗时正常。

本例只读查询提供两个固定课程。查询存在与否保持原有语义：找到返回 200，未找到返回 404；指标不能改变业务响应以获得漂亮数字。

## Timer 已包含次数

CourseCatalog 在构造时注册两个同名 Timer，标签 outcome 仅为 found、missing。find 开始时启动 Timer.Sample，完成内存查找后停止到对应 Timer，再返回 Optional。次数与耗时由 Micrometer 线程安全记录，不写共享自增字段，也不为同一事件重复增加 Counter。

Prometheus 将 learning.course.lookup 映射为 learning_course_lookup_seconds_*：count 表示次数，sum 表示累计秒数，max 是导出器所管理窗口中的最大值。业务查找只覆盖内存查找，不等于 HTTP 完整耗时。

默认没有 histogram/分位数，不能把累计平均当 p95。计数随进程重启而重置，不是持久化审计结果。

参考 [Micrometer Timer](https://docs.micrometer.io/micrometer/reference/concepts/timers.html)。

## 标签控制基数

每种指标名和标签值组合都会占用时间序列。用户 ID、课程 ID、原始 URL、搜索文本和异常消息可能让组合数无界增长，还可能泄漏敏感信息。

本例只有两个业务 outcome；一千个不同查询 ID 仍只创建两个业务 meter。Boot 的 HTTP 观测使用路由模板 /api/courses/{id}，不把成功请求的实际 ID 或 query 参数加入标签。默认 HTTP 指标由框架提供，不自己创建原始 URL 标签。

标签值少并不代表绝无泄漏，后续新增标签仍需评审。不要把 SQL、用户文本或内部异常堆栈当标签。

## 单独管理端口

业务服务器和管理服务器都绑定回环地址，管理服务器使用独立端口，只暴露 health、prometheus。业务端口无法读取 scrape，管理端口也不提供业务接口。env、heapdump、configprops、metrics、shutdown 均不暴露。

management.server.port 和 server.port 必须不同，独立管理地址才有意义。生产中不能把这种端口分离当认证或 TLS；同机进程仍可访问。管理端探针正常也不保证业务端口没有故障，业务请求仍需验证。

参考 [Boot 管理端口与地址](https://docs.spring.io/spring-boot/3.3/reference/actuator/monitoring.html)及 [Boot 指标集成](https://docs.spring.io/spring-boot/3.3/reference/actuator/metrics.html)。

## 验证

```bash
mvn -B -pl exercises/service-metrics-basics/starter,exercises/service-metrics-basics/solution -am clean verify
```

5 项单元测试通过 SimpleMeterRegistry 检查结果、计数、低基数与并发准确性。7 项 HTTP 测试运行两个随机端口，检查真实 Prometheus scrape、JVM 指标、HTTP 模板标签、404、端口隔离、敏感端点和独立探针。

SpringBootTest 默认只自动配置内存 registry，测试显式添加 @AutoConfigureObservability 才会启用真实 Prometheus exporter。参考 [Boot 指标测试说明](https://docs.spring.io/spring-boot/3.3/reference/testing/spring-boot-applications.html#testing.spring-boot-applications.metrics)。

Prometheus 输出是真实 exporter 的格式，不固定返回演示文本。测试不需要外部采集服务，也不能据此声称历史趋势、告警或集群采集已验证。

## 复习与下一步

- Timer 为什么通常不需要再加一个同事件 Counter？
- 为什么课程 ID 不适合成为指标标签？
- 业务 Timer 与 HTTP Timer 的耗时范围有何区别？
- 为什么管理端口的 health UP 不能代替业务 HTTP 检查？

下一步按[学习路线](../../roadmap/index.md)进入 Prometheus 采集与查询，将 scrape 快照连成可分析的时间序列。
