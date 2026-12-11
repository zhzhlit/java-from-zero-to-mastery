# 服务指标与可观测性练习

沿用 Java 21、Spring Boot 和 Actuator，新增由现有 Boot BOM 管理的 micrometer-registry-prometheus。不升级框架，不改变 service-health-basics 的端点策略。

## 任务与验证

starter 已提供只读课程、Controller、两个固定 outcome Timer 和双端口配置；先补全 CourseCatalog.find 的计时，再将 prometheus/prometheus.yml 的 metrics_path 改为本应用的 Actuator scrape 路径，最后修正 prometheus/alerts.yml 中目标不可抓取的判断。不将 id、标题或查询参数写入标签。按学习进度移除两个基础测试类和 PrometheusScrapingIT 的 @Disabled。

solution 默认运行 5 项 registry 单元测试和 7 项真实 HTTP 测试，另有 prometheus-it profile 启用的 8 项采集与告警测试。默认验证不需要 Docker 或外部 Prometheus：

```bash
mvn -B -pl exercises/service-metrics-basics/starter,exercises/service-metrics-basics/solution -am clean verify
java -jar exercises/service-metrics-basics/solution/target/service-metrics-basics-solution-0.8.15-SNAPSHOT-exec.jar --server.port=18082 --management.server.port=19092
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

管理端口的健康不保证业务端口或业务链路正常，仍需业务 HTTP 检查。直接运行 JAR 只导出 scrape，下面的可选 Compose 才启动 Prometheus；不安装主机级服务，不提供 Grafana、Alertmanager、通知投递、分布式 tracing 或生产可观测性平台。

## 测试覆盖

单元测试验证查询语义、两类计数、千个不同 ID 不增加 meter 数量，以及并发计数准确；registry 通过 @AfterEach 关闭。

HTTP 测试使用两个随机端口，验证真实 scrape、JVM/业务/HTTP 指标、端口隔离、敏感端点隐藏、路径模板标签、404 与业务计数、探针隐藏细节。对 HTTP 观测完成使用有界 Awaitility，不靠固定 sleep；不假定不同测试执行前计数为零。

SpringBootTest 默认不自动配置非内存 registry，HTTP 测试显式使用 @AutoConfigureObservability 启用真实 exporter。不能用普通内存 registry 的测试通过来宣称 Prometheus scrape 已验证。

课程见 [服务指标与低基数标签](../../docs/zh-CN/guide/08-microservices-cloud-native/08-service-metrics.md)。

## Prometheus 采集与查询

使用官方 Prometheus v3.16.0 固定多架构摘要，配置复制进镜像，不挂载宿主目录或 Docker socket。应用仍以 UID 10001 运行，两个容器使用只读根文件系统、资源上限和最小权限；Prometheus 在项目命名卷写入 TSDB，/tmp 使用有限大小的 tmpfs。

```bash
mvn -B -pl exercises/service-metrics-basics/solution -am verify -Pprometheus-it
```

显式 profile 要求可用的 Docker CLI、Compose、Linux 引擎和镜像来源；缺少环境直接失败，不用假设跳过冒充成功。测试使用唯一项目名和随机回环端口，promtool 校验配置后验证 5 项采集场景：目标和端口隔离、计数/rate/范围查询、低基数标签、目标停机恢复、Prometheus 容器重建后的历史数据；另有 3 项告警测试，见下节。最后只清理自己的容器、卷和本地镜像标签，不执行 prune；失败日志保留在 JUnit 临时目录。

随机宿主端口可能在 stop/start 后重新分配，测试恢复应用后通过 inspect 重新获取映射，不继续访问旧端口，也不改用固定端口隐藏问题。

手动运行前先完成 package，再在 solution 目录使用专用项目名；若已有同名项目或端口占用，请另选名字/端口，不覆盖他人资源。

```bash
mvn -B -pl exercises/service-metrics-basics/solution -am package
cd exercises/service-metrics-basics/solution
docker compose --project-name java-mastery-metrics config --quiet
docker compose --project-name java-mastery-metrics up --build --detach
docker compose --project-name java-mastery-metrics exec -T prometheus promtool check config /etc/prometheus/prometheus.yml
curl -i http://127.0.0.1:19090/-/ready
curl -i http://127.0.0.1:18082/api/courses/1
curl -i http://127.0.0.1:18082/api/courses/999
curl --get --data-urlencode 'query=up{job="course-service"}' http://127.0.0.1:19090/api/v1/query
curl --get --data-urlencode 'query=learning_course_lookup_seconds_count{job="course-service"}' http://127.0.0.1:19090/api/v1/query
curl --get --data-urlencode 'query=sum by (outcome) (rate(learning_course_lookup_seconds_count{job="course-service"}[1m]))' http://127.0.0.1:19090/api/v1/query
docker compose --project-name java-mastery-metrics down
```

up 返回不等于应用已就绪；先检查 ready 和目标 up，按需要再次查询，不用固定 sleep 假装成功。采集间隔 2 秒、超时 1 秒仅用于本地教学。rate 至少需要两个样本，初始可能为空或为 0；只有请求增长才应出现正速率。查询参数用 URL 编码，JSON 按 status、resultType 和 result 解释。

Compose 仅在容器环境把应用和管理监听地址改为 0.0.0.0；宿主只发布业务 18082 与 Prometheus 19090 到 127.0.0.1，不发布管理 9091。采集目标是 app:9091，不是 Prometheus 容器自身的 localhost。本地 JAR 的回环默认值不变。可用 LEARNING_HTTP_PORT、LEARNING_PROMETHEUS_PORT 调整宿主端口。

up=1 说明目标本次可抓取，不代表业务没有 404 或错误；Prometheus 自身 ready 也不代表目标正常。停 app 后，up 会随下一次抓取变为 0，Prometheus 可继续查询历史数据；start app 后观察 up 恢复，不修改失败样本。

TSDB 使用项目命名卷，保留时间 2 小时、保留大小 128MB 是练习配置，不是严格卷配额或备份策略。down 保留卷；确认本项目数据不再需要时，才用 `docker compose --project-name java-mastery-metrics down --volumes --rmi local` 删除。不要对其他项目运行清理命令。

Prometheus UI/API 没有认证或 TLS，只面向本机教学，不应改成公网发布。Docker 网络和不发布管理端口不是认证，Docker 管理员及可加入该网络的其他容器仍可访问。此例不提供 HA、跨版本迁移或生产容量/安全保证。

后续见 [Prometheus 采集与查询](../../docs/zh-CN/guide/08-microservices-cloud-native/09-prometheus-scraping.md)。

## 告警规则与验证

prometheus.yml 通过 rule_files 加载 alerts.yml，每秒评估。CourseServiceDown 使用 `up{job="course-service"} == 0`，持续 4 秒后从 pending 进入 firing；下一次健康评估解除。不使用 `== bool 0`：告警根据返回向量是否包含元素触发，而不是根据元素值是否为 1。2 秒抓取、1 秒评估和 4 秒等待都只用于教学。

8 项集成测试中的 3 项新增验证分别是：promtool 确定性规则测试、真实 API 的 pending/firing/解除、业务 404 不触发抓取失败告警。promtool 的 6 组输入覆盖健康、短暂中断、持续中断、恢复、缺失序列、无关 job；同时核对阈值时间和告警标签/注解。测试数据在 src/test/resources/prometheus/alerts.test.yml，运行时复制到容器 /tmp，不打入发布镜像。

手动启动上节 Compose 后可检查：

```bash
docker compose --project-name java-mastery-metrics exec -T prometheus promtool check rules /etc/prometheus/alerts.yml
curl http://127.0.0.1:19090/api/v1/alerts
docker compose --project-name java-mastery-metrics stop app
curl --get --data-urlencode 'query=up{job="course-service"}' http://127.0.0.1:19090/api/v1/query
curl http://127.0.0.1:19090/api/v1/alerts
docker compose --project-name java-mastery-metrics start app
```

状态变化取决于抓取与评估，单次请求可能仍看到旧状态；按状态再次查询，不把固定 sleep 当成验证。start 后随机端口可能变化，手动配置默认固定端口则不受影响。

规则只处理仍被发现的目标抓取失败。目标从配置移除或时间序列缺失不会被 `up == 0` 捕获，空向量不代表业务健康；本阶段未实现 absent 类告警。业务 404 也不等于抓取失败。firing 仅是 Prometheus 规则状态，不代表通知已送达；没有配置 Alertmanager、邮件或消息通知。

课程见 [Prometheus 告警规则与验证](../../docs/zh-CN/guide/08-microservices-cloud-native/10-prometheus-alert-rules.md)。
