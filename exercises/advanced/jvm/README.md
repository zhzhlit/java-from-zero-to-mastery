# JVM 内存与 JFR 观察练习

使用 Java 21 自带 ManagementFactory 和 MXBeans 读取当前 JVM。不新增第三方运行时依赖，不分配大对象制造 OOM，不调用 System.gc，不生成堆转储。

## 任务与验证

- JvmMemoryDiagnostics.capture：读取 PID、虚拟机名称/版本、运行时间、可用处理器、堆/非堆及 GC 指标。
- describeMemory：保留原始字节数，将 init/max 的 -1 表示为 undefined。
- usedFraction：max 大于零才返回 used/max；max 为 -1 或零时返回 OptionalDouble.empty。
- format：显示明确单位，将 GC 的 -1 表示为 unavailable，不与真实零混淆。
- ObservedTasks.call：记录固定操作名、是否成功和任务经历时间，保留正常返回及失败传播。
- TaskObservationSummary.read：流式读取可信 JFR，只汇总本练习事件。

starter 提供可编译骨架，16 项测试在两个测试类上使用 `@Disabled`；完成对应方法后移除标记。基础模型、事件类型及演示入口已提供。solution 启用全部测试，其中内存诊断 8 项，JFR 观察 8 项。

```bash
mvn -B -pl exercises/advanced/jvm/starter -am test
mvn -B -pl exercises/advanced/jvm/solution -am verify
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo
```

报告包含 PID、VM、Uptime (ms)、Available processors、Heap、Non-heap 和每个 GC 的累计计数/耗时。具体数值、GC 名称和数量由运行环境决定，不提供固定输出承诺。

## API 与测试边界

JvmSnapshot 校验正 PID、非负运行时间、至少一个可用处理器和非空白 VM 名称/版本，复制 GC 列表。MemoryUsage 自身校验 used、committed 和已定义 max 的大小关系；GC 计数与时间允许 -1，不接受更小负数。

8 项测试覆盖原始字节、未知/零上限、GC 未知与零的区别、列表复制、非法输入、实时采集基本约束、完整报告及 CLI 参数。固定样本用于精确断言；实时测试不要求特定 GC、内存大小、收集次数或耗时，不以测试制造 GC。

读取不同 MXBean 是多次观察，不是同一时刻的全局原子快照。GC 次数与时间也分别读取；不要据此拼出精确的跨指标因果关系。堆与非堆不是进程 RSS，不能相加冒充全部进程内存；undefined 不等于零或无限。

## 观察自身演示进程

终端一启动有界等待（无参数时立即退出）：

```bash
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo --hold-seconds 30
```

终端二将下面的 PID 替换为终端一报告的实际 PID，只观察自己的演示进程：

```bash
jcmd PID VM.version
jcmd PID GC.heap_info
```

需要同机器、同有效用户/组和允许 attach 的 JVM；受限容器或禁用 attach 时可能失败。先读报错与目标进程状态，不扩大权限或改为检查其他进程。不要使用 PID 0 或主类匹配批量诊断。GC.heap_info 是诊断请求而非零开销读取，输出格式不应作为程序解析契约。

--hold-seconds 只接受 1 到 60 秒，参数在采集前校验；中断直接向调用方传播。等待仅为人工观察保留进程，不提供性能采样器或常驻监控服务。

本练习不做泄漏判断、GC 调优、强制回收或 heap dump。单次高占用不证明泄漏；堆转储可能含敏感数据，不能把它当作默认诊断动作。

- [MemoryUsage](https://docs.oracle.com/en/java/javase/21/docs/api/java.management/java/lang/management/MemoryUsage.html)
- [GarbageCollectorMXBean](https://docs.oracle.com/en/java/javase/21/docs/api/java.management/java/lang/management/GarbageCollectorMXBean.html)
- [jcmd](https://docs.oracle.com/en/java/javase/21/docs/specs/man/jcmd.html)

## JFR 任务观察

```bash
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.TaskObservationDemo
```

演示不接受参数；创建独立临时目录，在其中保存 course-operations.jfr，不覆盖已有业务文件。它显式启用 CourseOperationEvent，阈值为零，不请求堆栈；完成两个同步示例任务后停止、dump 并关闭自己创建的 Recording。输出实际文件路径、观察次数 2、失败数 0、总经历时间及最长经历时间。耗时随环境变化，不提供固定数值。

使用实际输出路径检查文件：

```bash
jfr summary /actual/path/course-operations.jfr
jfr print --events io.github.javamastery.CourseOperation /actual/path/course-operations.jfr
```

CourseOperationEvent 默认禁用，观察器只接受 COURSE_LOOKUP 与 CATALOG_REFRESH 两种固定操作名，不把 enum 对象直接作为 JFR 字段（字段使用 name 字符串）。自定义载荷只有 operation 与 succeeded，不保存参数、返回值或异常消息。JFR 仍可能含线程及 JVM 元数据，不能据此承诺整个文件无敏感信息；不要直接公开生产录制文件。

ObservedTasks.call 先校验参数，再 begin；正常返回（含 null 或 false）标记 succeeded，finally 中 end 并按 shouldCommit 决定提交。此标记仅表示没有抛出异常，不证明业务成功或事务提交。未启用该事件时任务仍执行；任务失败时不重试、不吞异常，也不自动启动记录器。事件时长围绕同步 task.call，不涵盖其返回后仍在进行的异步工作。

TaskObservationSummary 使用 RecordingFile 逐条读取，不把所有事件保留为列表。只汇总匹配事件名的 count、failures、totalDuration、longestDuration；忽略其他类型，缺失或损坏文件的 I/O 错误直接传播。文件必须来自可信来源且使用本练习的事件结构，这不是任意 JFR 的安全校验器或跨版本分析平台。

演示设置 2 MiB 的保留大小策略，不是硬磁盘配额或 dump 文件大小保证。阈值、记录窗口、保留策略和数据丢失都可能影响观察到的事件，count 不能冒充所有业务调用数。同 JVM 内同类型事件可以来自多个线程，不提供请求隔离。并发任务的总时长可大于录制窗口，不是进程运行时间、CPU 使用量或吞吐量。

8 项 JFR 测试使用真实 Recording 与 JUnit 临时文件，覆盖返回值/null、按原始事件汇总耗时、异常与 Error、禁用、输入校验、空/无关事件、摘要校验、坏文件及载荷字段。不依赖固定耗时、sleep 或强制 GC；测试关闭自己的记录器，不接管其他记录。

- [Event API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/Event.html)
- [Recording API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/Recording.html)
- [RecordingFile API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/consumer/RecordingFile.html)
- [jfr 命令](https://docs.oracle.com/en/java/javase/21/docs/specs/man/jfr.html)
