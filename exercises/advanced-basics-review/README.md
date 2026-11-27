# Java 高级综合复盘练习

组合已有 concurrency-basics-solution 与 jvm-basics-solution，构建一致目录预览。不新增第三方依赖，不重写线程执行、资源许可或 JFR 引擎。

## 任务与验证

- CoursePreviewService.preview：校验请求，捕获一次目录快照，组合资源许可、JFR 与批次执行。
- PreviewBatch：保留本次目录版本及输入顺序的不可变结果。
- AdvancedReviewDemo：由调用方持有虚拟线程执行器和自己的 Recording，输出预览与观察摘要。

starter 的 preview 为可编译骨架，8 项测试类级 `@Disabled`；完成后移除标记。模型、构造器和演示入口已提供；底层能力直接复用前章 solution，避免重复完成前面的练习。solution 启用全部测试。

```bash
mvn -B -pl exercises/advanced-basics-review/starter -am test
mvn -B -pl exercises/advanced-basics-review/solution -am verify
mvn -B -pl exercises/advanced-basics-review/solution -am package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
java -cp 'exercises/advanced-basics-review/solution/target/classes:exercises/advanced-basics-review/solution/target/dependency/*' io.github.javamastery.exercises.advanced.AdvancedReviewDemo
```

稳定输出部分：

```text
Catalog version: 1
Titles in request order: [JVM 观察, Java 高级]
Observed lookups: 2
Failed lookups: 0
Executor terminated: true
```

PID 和独立临时目录中的 preview.jfr 路径随运行变化。演示不接受参数，不覆盖业务文件，也不接管其他 JVM 或记录器。Windows 运行时将 classpath 列表分隔符改为 `;`，并使用适合当前终端的引号。

## 请求与快照

每批最多 1000 个 ID，不接受 null 列表、null 元素、非正数或不在本次目录中的 ID。先复制请求，再捕获一次 PublishedCourseCatalog.Snapshot，全部 ID 校验完成才提交任务。重复 ID 合法，会重复查询；空列表返回当前版本的空结果，不调用 lookup。

timeout 沿用 BatchTaskRunner 的约定：大于零、不超过一分钟；任务批次共用预算，从调用 runner 执行时开始，不包含前面的请求复制与校验。结果按请求顺序返回，本例不返回部分成功列表。DetailsLookup 的异常保留为 ExecutionException 的 cause；null details 也使任务失败。拒绝、调用方中断与超时沿用执行器及 BatchTaskRunner 的行为，不改成空结果。

同一批次的标题和版本来自同一份不可变快照，即使等待期间发布新目录也不混读。该保证不覆盖 DetailsLookup 在其他系统中读取的动态数据，不是跨系统原子快照、事务或“永远最新”。保留批次结果也会保留相应字符串。

## 资源与记录边界

ResourceLimitedTasks 由调用方共享，许可覆盖同步 lookup 和预览值构造；DetailsLookup 必须可并发调用，并自行设置 I/O 超时、处理取消。每个批次创建独立限流器不能限制同一个下游。虚拟线程只由演示的执行器选择，服务借用执行器，并不强制它必须是虚拟线程。

包装顺序是“取得许可 → JFR begin → lookup → 构造结果 → JFR end → 归还许可”。因此等许可的时间计入批次预算，但不在 lookup 事件时长中；JFR count 是实际进入被观察区域的次数，不是提交数或请求 ID 数。取消与取得许可并发时，事件数也不能用作“任务从未开始”的证明。

服务不启动/停止 Recording，也不关闭借用的执行器。调用方负责等待真正退出再关闭自己的资源。超时只请求取消，未退出的任务仍持有许可；不会回滚 lookup 已发生的副作用。若任务忽略中断，调用方的 ExecutorService.close 仍可能长时间等待。

JFR 自定义字段仅使用前章的固定操作名与正常返回标记；不放入课程 ID、标题、详情或异常消息。succeeded 不等于业务成功，文件仍可能有线程/JVM 元数据，不应直接公开生产录制。

## 覆盖与范围

8 项测试覆盖请求顺序/重复/空列表、处理中发布新目录、跨批次共享许可、失败 cause 与 JFR/许可归还、超时取消及借用执行器复用、输入校验、拒绝、不可变结果。latch 负责协调，超时用例验证真实批次预算，不用 sleep；不依赖固定纳秒值或调度胜者。

本例的 lookup 是注入的同步边界，演示只返回本地合成详情，不连接真实数据库或远端服务。它没有缓存、持久化、自动重试、分布式限流、吞吐量基准或生产采样配置。

本模块在 classpath 上组合前章能力，不声称新增 JPMS 隔离；模块访问边界仍由 modularity-basics 的独立消费者编译测试验证。JVM 管理指标也只是演示末尾的独立观察，不和本批次组成原子采样。
