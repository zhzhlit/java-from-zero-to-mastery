---
title: Java 高级综合复盘
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-27"
---

# Java 高级综合复盘

## 目标与入口

- 从同一目录快照生成并发预览，保持版本与标题一致。
- 在批次之间共享资源上限，明确执行器与记录器的所有权。
- 将请求预算、许可等待、任务事件和真正退出分开观察。

先完成[安全发布](./04-memory-model-publication.md)、[虚拟线程与资源限流](./06-virtual-thread-limits.md)和 [JFR 事件](./08-jfr-task-observation.md)。本章新增 advanced-basics-review，复用前章 solution，不新增第三方依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced-basics-review/starter)：补全 CoursePreviewService.preview，启用 8 项测试。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced-basics-review/solution)：完整组合、真实 JFR 测试及演示。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced-basics-review#readme)：运行命令、输入和行为边界。

```bash
mvn -B -pl exercises/advanced-basics-review/starter -am test
mvn -B -pl exercises/advanced-basics-review/solution -am verify
```

## 一批请求只选择一个版本

目录发布者可以持续替换 Map。若每个任务单独读取最新目录，批次可能混合不同版本；先捕获一次 Snapshot，再从同一个 Map 取得所有标题，才有可解释的版本号。

本例先复制最多 1000 个请求 ID，捕获快照，校验所有 ID，再构造任务。重复 ID 按输入顺序重复查询，未知 ID 在提交前失败；它不是业务幂等接口。结果中的版本只对应目录标题，不承诺注入的 DetailsLookup 与其他系统也处于该版本。

测试在首个查询进入后发布新目录，再放行批次，验证返回仍使用旧版本与旧标题。这不是让测试选定某种随机竞争结果，而是明确控制发布发生在批次中间。

## 组合现有能力，不复制它们

```text
请求非空/数量校验与复制
  → 捕获一次目录快照
  → 校验快照中的全部 ID
  → BatchTaskRunner 提交任务
  → ResourceLimitedTasks 获取许可
  → ObservedTasks 记录同步查询与结果构造
  → 归还许可
  → 按输入顺序形成不可变 PreviewBatch
```

ResourceLimitedTasks 来自调用方，共享实例使多个批次竞争同一个资源预算；DetailsLookup 也可能并发调用，必须线程安全，并负责自己的 I/O 超时和中断处理。

服务借用 ExecutorService，不关闭它。演示使用 newVirtualThreadPerTaskExecutor，但服务本身不把执行器类型写死，也不创建第二套任务引擎。空批次不调用查询，失败不伪装成空结果或部分成功。

## 四种时间与状态不能混淆

批次预算从调用 BatchTaskRunner 执行时开始，不包含请求复制与预先校验；它覆盖任务的许可等待和执行。JFR 事件却在取得许可后才 begin，因此不包含等许可时间。观察事件 count 不等于提交数量，未取得许可就取消的任务可能没有 lookup 事件。

Future 已取消也不证明任务体已退出。取消与取许可存在竞态，不能根据超时或事件数断言外部副作用从未发生。服务不自动重试，也不替调用方回滚详情查询中的副作用。

正常任务异常保留在 ExecutionException.cause，超时请求取消未完成任务，调用方中断继续传播。BatchTaskRunner 不是 fail-fast；有失败成员时也可能等待其他成员完成或预算到期。外层 close 仍等待执行器中的任务，不能用批次预算冒充整个关闭流程的时间上限。

## 演示与诊断证据

```bash
mvn -B -pl exercises/advanced-basics-review/solution -am package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
java -cp 'exercises/advanced-basics-review/solution/target/classes:exercises/advanced-basics-review/solution/target/dependency/*' io.github.javamastery.exercises.advanced.AdvancedReviewDemo
```

演示返回版本 1，标题顺序为 JVM 观察、Java 高级，实际 lookup 事件 2 个、失败 0 个，执行器最终终止；PID 与临时 preview.jfr 路径是动态值。录制与执行器都由演示持有，任务真正完成后停止并保存自己的录制，不接管其他应用。

详情只是本地合成字符串，不代表真实远端服务的性能。自定义事件不记录课程内容，但 JFR 仍可能包含线程和 JVM 元数据。末尾读取的 JVM PID 也是独立管理指标，不和目录快照组成全局原子报告。

8 项测试覆盖一致批次、共享许可、失败记录、超时、拒绝和输入边界；没有固定耗时或吞吐量断言。本章不扩展生产容量选型、CPU 基准、缓存、跨进程事务或自动调优。

## 阶段复习

| 能力 | 本章使用方式 | 保留边界 |
| --- | --- | --- |
| 安全发布 | 捕获一次不可变目录快照 | 不保证所有系统处于同一版本 |
| 虚拟线程 | 演示执行器按任务创建线程 | 不增加下游资源容量 |
| 资源许可 | 多批次共享限流器 | 不限制总请求载荷或每秒速率 |
| JFR | 记录取得许可后的同步查询 | 不覆盖许可等待、不是性能结论 |
| JVM 指标 | 演示读取自身 PID | 不是全局原子采样 |
| JPMS | 继续使用前章独立消费者验证 | 本章 classpath 组合不新增模块隔离 |

1. 为什么一次读取快照比任务分别“读最新”更适合返回批次版本？
2. JFR 查询次数为什么可能少于提交数？
3. 超时后重试查询前，还需要考虑哪些副作用？
4. 谁应该关闭执行器和 Recording？
5. 为什么不能拿这次演示证明虚拟线程更快？

下一步进入微服务与云原生阶段，先学习[健康检查与就绪状态](../08-microservices-cloud-native/01-service-health-probes.md)，继续按[学习路线](../../roadmap/index.md)推进。
