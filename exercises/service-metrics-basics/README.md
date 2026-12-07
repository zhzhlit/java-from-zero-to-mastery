# 服务指标与可观测性练习

沿用 Java 21、Spring Boot 和 Actuator，新增由现有 Boot BOM 管理的 micrometer-registry-prometheus。不升级框架，不改变 service-health-basics 的端点策略。

## 任务与验证

starter 已提供只读课程、Controller、两个固定 outcome Timer 和双端口配置；补全 CourseCatalog.find，用 Timer.Sample 记录查询耗时，found/missing 分开统计，不将 id、标题或查询参数写入标签。完成后移除两个测试类的 @Disabled。

solution 提供 5 项 registry 单元测试和 7 项真实 HTTP 测试。默认验证不需要 Docker 或外部 Prometheus：

```bash
mvn -B -pl exercises/service-metrics-basics/starter,exercises/service-metrics-basics/solution -am clean verify
java -jar exercises/service-metrics-basics/solution/target/service-metrics-basics-solution-0.8.7-SNAPSHOT-exec.jar --server.port=18082 --management.server.port=19092
```

端口占用时选择其他空闲端口，两端口必须不同。等终端报告两个服务器启动后，在另一终端执行：

```bash
curl -i http://127.0.0.1:18082/api/courses/1
curl -i http://127.0.0.1:18082/api/courses/2
curl -i http://127.0.0.1:18082/api/courses/999
curl -H 'Accept: text/plain; version=0.0.4' http://127.0.0.1:19092/actuator/prometheus
curl -i http://127.0.0.1:19092/actuator/health/readiness
curl -i http://127.0.0.1:18082/actuator/prometheus
```

最后一条预期 404，未找到的课程同样是 404，不改成成功响应来修饰指标。停止服务用启动终端的 Ctrl+C。

## 指标含义

- learning.course.lookup 是业务查找 Timer，只有 outcome=found/missing 两种标签集合；Timer 自带次数与总耗时，不额外创建重复计数 Counter。
- Prometheus 暴露 learning_course_lookup_seconds_count、_sum 及 _max 等样本，时间单位为秒；一次 scrape 是当前快照，不是历史趋势。
- http.server.requests 由 Boot 自动记录 HTTP 请求，成功请求使用 /api/courses/{id} 路径模板，不为每个课程 ID 创建时间序列。业务查找耗时不等于 HTTP 全链路耗时。
- JVM 内存等通用指标来自 Actuator/Micrometer binder，不手写 JVM 数据采集器。

统计是进程内指标，重启会重置。Timer 的 count 不能代替业务审计或持久化记录。未启用 histogram 或分位数，不能从单次 _sum/_count 宣称得到 p95。

## 暴露边界

业务默认 127.0.0.1:8080，管理默认 127.0.0.1:9091。只在管理端口暴露 health、prometheus，禁止 env、heapdump、configprops、metrics 和 shutdown；管理端口也不提供业务 Controller。use-global-registry=false 避免向静态全局 registry 追加本应用指标。

双端口与回环绑定不是鉴权。当前服务没有管理端认证/TLS，同机进程仍可读取指标；不要直接改成公网绑定。生产采集需要独立审查网络策略、TLS、认证与数据泄漏风险，容器里的 127.0.0.1 也不是其他容器可直接访问的地址。

管理端口的健康不保证业务端口或业务链路正常，仍需业务 HTTP 检查。这个阶段只导出真实 scrape 数据，不安装 Prometheus/Grafana，不提供告警、分布式 tracing 或生产可观测性平台。

## 测试覆盖

单元测试验证查询语义、两类计数、千个不同 ID 不增加 meter 数量，以及并发计数准确；registry 通过 @AfterEach 关闭。

HTTP 测试使用两个随机端口，验证真实 scrape、JVM/业务/HTTP 指标、端口隔离、敏感端点隐藏、路径模板标签、404 与业务计数、探针隐藏细节。对 HTTP 观测完成使用有界 Awaitility，不靠固定 sleep；不假定不同测试执行前计数为零。

SpringBootTest 默认不自动配置非内存 registry，HTTP 测试显式使用 @AutoConfigureObservability 启用真实 exporter。不能用普通内存 registry 的测试通过来宣称 Prometheus scrape 已验证。

课程见 [服务指标与低基数标签](../../docs/zh-CN/guide/08-microservices-cloud-native/08-service-metrics.md)。
