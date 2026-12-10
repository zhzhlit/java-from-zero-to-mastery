# Prometheus 告警规则与验证

## 本章目标

承接 [Prometheus 采集与查询](./09-prometheus-scraping.md)，为已观测到的抓取失败定义一条可验证的告警。继续使用 [service-metrics-basics](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-metrics-basics)，不增加业务接口或外部通知渠道。

starter 先完成计时与采集路径，再修正 prometheus/alerts.yml 的表达式并移除测试类上的 @Disabled。solution 提供完整规则与两层验证。

## 从表达式到告警状态

```yaml
groups:
  - name: course-service
    rules:
      - alert: CourseServiceDown
        expr: up{job="course-service"} == 0
        for: 4s
        labels:
          severity: warning
        annotations:
          summary: Course service target is down
          description: Prometheus cannot scrape {{ $labels.instance }}.
```

prometheus.yml 的 rule_files 加载 /etc/prometheus/alerts.yml，evaluation_interval 为 1 秒。抓取间隔 2 秒与规则评估间隔是不同配置。镜像复制配置和规则，修改宿主文件后需要重新构建，不假定容器自动同步。

- 表达式没有返回元素时，规则对该标签集合不活跃。
- 抓取失败使 up 为 0，比较表达式保留该元素，告警进入 pending。
- 条件持续满足 for 后，在后续评估进入 firing。
- 健康抓取使表达式不再返回该元素，下一次评估解除；本例没有 keep_firing_for。

for 是规则持续满足的等待时间，不是通知重试间隔。这里的秒级配置只是教学设置，不是生产阈值。服务停止时刻不等于首次失败抓取或首次失败评估时刻，不能据此承诺恰好 4 秒后触发。

不要写成 `up{job="course-service"} == bool 0`：bool 比较会保留健康目标的元素并赋值 0，而告警判断的是向量中有没有元素，仍可能产生误报。健康样本测试必须存在。

参考 [Prometheus 告警规则](https://prometheus.io/docs/prometheus/latest/configuration/alerting_rules/)。

## 确定性规则测试

src/test/resources/prometheus/alerts.test.yml 使用 1 秒输入间隔，提供 6 组时间序列：

| 场景 | 验证内容 |
| --- | --- |
| 持续健康 | 不产生 firing 告警 |
| 短暂中断 | 未满等待时间就恢复，不产生 firing 告警 |
| 持续中断 | 首次失败在第 1 秒，第 4 秒尚未 firing，第 5 秒 firing |
| 恢复 | 第 5 秒 firing，第 6 秒健康后解除 |
| 缺失序列 | 空输入不产生本条告警，不等于业务健康 |
| 无关 job | 其他任务的失败不触发课程服务告警 |

测试同时核对 job、instance、severity 与模板展开后的注解。promtool check rules 只证明规则可加载；promtool test rules 才用输入样本核对预期。两者都不能证明真实容器网络和采集链路可用。

集成测试将测试数据复制到容器 /tmp，使用镜像自带的同版本 promtool 执行，不引入宿主目录挂载，不将测试数据打入发布镜像。/tmp 使用有限大小的 tmpfs，根文件系统仍只读。

参考 [规则单元测试格式](https://prometheus.io/docs/prometheus/latest/configuration/unit_testing_rules/)。

## 真实状态与业务边界

真实集成测试先确认目标 up=1 且无告警，停止 app 后确认 up=0，并通过 /api/v1/alerts 依次检查 pending 和 firing；恢复 app 后确认 up=1 且告警解除。轮询有时间上限，恢复应用后重新查询随机宿主端口。

另一项测试请求不存在的课程，保留业务 404，在跨越规则等待时间的持续观察内确认 up=1、无告警。业务失败率和抓取失败不是同一信号，不修改业务响应来让监控“变绿”。

up=0 只覆盖仍在发现列表中的失败目标。删除目标配置、缺失序列或 Prometheus 自身停止不能靠这条规则完整发现；本章未增加 absent 或外部监控。标签只使用 job、instance、severity，不加入课程 ID、用户或异常全文。

firing 不是通知送达。本例没有 Alertmanager，也没有邮件、短信、Webhook；不把规则 API 的成功误报为通知链路验证。UI/API 仍无认证和 TLS，只绑定宿主回环地址。

## 验证

```bash
mvn -B -pl exercises/service-metrics-basics/starter,exercises/service-metrics-basics/solution -am clean verify
mvn -B -pl exercises/service-metrics-basics/solution -am verify -Pprometheus-it
```

默认 12 项测试不需要 Docker。显式 profile 运行 8 项集成测试：原有 5 项采集/查询场景，以及本章的规则测试、真实告警状态、业务 404 三项。starter 对应测试保留 @Disabled，供逐步完成练习后启用。缺少 Docker、Compose 或 Linux 引擎时显式失败，不自动跳过。

手动启动、查询、停止与项目级清理命令见模块 README。自动测试只清理自己唯一项目名下的资源，不执行全局 prune。

## 复习与下一步

- 为什么 up 为 0 与缺失 up 序列需要不同规则？
- 为什么 `== bool 0` 不适合直接作为本条告警表达式？
- 为什么规则测试通过仍需要真实 API 集成测试？
- 为什么 firing 不能证明通知送达？

下一步学习 [链路追踪与上下文传播](./11-trace-context-propagation.md)。
