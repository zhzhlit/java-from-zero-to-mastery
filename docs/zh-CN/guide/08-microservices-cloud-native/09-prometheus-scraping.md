# Prometheus 采集与查询

## 本章目标

承接[服务指标与低基数标签](./08-service-metrics.md)，让导出的 scrape 真正进入 Prometheus，再通过 HTTP API 查询、观察目标故障与历史数据。

继续使用 [service-metrics-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-metrics-basics)。starter 保留基础设施，先完成前章的查询计时，再修正 prometheus.yml 中的 metrics_path；启用 PrometheusScrapingIT，不能只凭 promtool 语法通过认定采集成功。

## 从应用到时间序列

应用在容器的 9091 管理端口提供 /actuator/prometheus。Prometheus 用 job=course-service 定义目标 app:9091，通过 Compose DNS 访问它；localhost 指当前容器，不能代替服务名。

本例显式使用已验证的 PrometheusText0.0.4 协议，每 2 秒抓取一次、1 秒超时。这个高频配置只为短时教学验证，不是生产采集建议。scrape_timeout 不能超过 scrape_interval。

Prometheus 宿主接口只绑定 127.0.0.1:19090，业务接口绑定 127.0.0.1:18082，管理端口不发布。Compose 通过环境变量覆盖容器监听地址，不修改本地 JAR 的回环默认值。网络隔离不等于认证或 TLS，不应直接对公网开放。

参考 [Prometheus 配置](https://prometheus.io/docs/prometheus/latest/configuration/configuration/)。

## 三个不同的成功状态

- promtool check config 只校验配置，不能证明目标可达或已产生业务数据。
- /-/ready 表示 Prometheus 可以服务请求，不代表某个抓取目标健康。
- up{job="course-service"} 为 1 表示本次目标抓取成功，0 表示抓取失败；业务查询返回 404 并不会使 scrape 必然失败。

测试停掉 app，确认 up 变为 0，而 Prometheus 仍 ready；恢复后确认 up 再变为 1。不把失败值改成 1，也不以 Prometheus 自身存活掩盖目标故障。

## 查询计数、速率和范围

先通过业务端生成找到/未找到的请求，再查询：

```text
learning_course_lookup_seconds_count{job="course-service"}
sum by (outcome) (rate(learning_course_lookup_seconds_count{job="course-service"}[1m]))
```

第一条是当前累计次数，进程重启会重置。第二条是按 outcome 聚合的每秒事件速率，不是原始计数差；至少两个样本才可计算。样本不足可能为空，没有新请求时可以为 0。先 rate 再聚合，避免把跨实例的重置混在一起。

即时查询访问 /api/v1/query；范围查询访问 /api/v1/query_range，传入 query、start、end、step。step 是查询计算的时间间隔，不会改变抓取配置，也不保证每个点都有原始样本。

HTTP 200 之外还要核对 JSON 的 status、data.resultType 和 result。即时查询可能返回空 vector，这不是自动等同于 0；范围查询返回 matrix，每个序列有时间戳和值。不要把 JSON 字符串中的数值误当作任意展示文本。

参考 [Prometheus HTTP API](https://prometheus.io/docs/prometheus/latest/querying/api/)与 [rate 函数](https://prometheus.io/docs/prometheus/latest/querying/functions/#rate)。

## 标签与保留数据

业务查找只有 found/missing 两种 outcome。Prometheus 补充 job 和 instance，成功 HTTP 请求保留 /api/courses/{id} 路径模板，不把实际 ID 或查询用户写进标签。

Prometheus 的 TSDB 使用项目专用命名卷。容器替换后可以通过原时间戳查询历史 up 样本；这与应用重启后业务累计计数重置是两回事。保留时间/大小不是严格磁盘配额，更不是备份或 HA；WAL 和运行数据仍需容量监控。

基础镜像固定版本和摘要，更新后应重测配置、API 和已有数据兼容性。实验结束 down 保留卷，删除卷必须显式确认；自动测试只删除它自己的随机项目。

## 验证

```bash
mvn -B -pl exercises/service-metrics-basics/starter,exercises/service-metrics-basics/solution -am clean verify
mvn -B -pl exercises/service-metrics-basics/solution -am verify -Pprometheus-it
```

默认 12 项测试不依赖 Docker，本章的 5 项采集测试只有显式 profile 启用。它们运行真实 Prometheus，通过 JSON API 验证采集目标、计数/rate/范围数据、低基数标签、停机恢复以及容器重建后的历史查询；模块另含下一章的 3 项告警测试。端口和项目名随机隔离，轮询有界，不以固定等待时间代替状态。

手动运行、查询与清理命令见模块 README。测试成功不是生产安全、容量或多平台运行保证；告警规则见下一章，本章不提供 Grafana、远程写入或备份恢复。

## 复习与下一步

- 为什么 Prometheus ready 与目标 up 是两个问题？
- 空 vector 与数值 0 有什么区别？
- 为什么查询 step 不是抓取间隔？
- 为什么保留了 TSDB 历史，应用累计计数仍可能重置？

下一步学习 [Prometheus 告警规则与验证](./10-prometheus-alert-rules.md)，为已观测到的状态定义可检验的规则。
