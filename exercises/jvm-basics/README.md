# JVM 内存与运行时诊断练习

使用 Java 21 自带 ManagementFactory 和 MXBeans 读取当前 JVM。不新增第三方运行时依赖，不分配大对象制造 OOM，不调用 System.gc，不生成堆转储。

## 任务与验证

- JvmMemoryDiagnostics.capture：读取 PID、虚拟机名称/版本、运行时间、可用处理器、堆/非堆及 GC 指标。
- describeMemory：保留原始字节数，将 init/max 的 -1 表示为 undefined。
- usedFraction：max 大于零才返回 used/max；max 为 -1 或零时返回 OptionalDouble.empty。
- format：显示明确单位，将 GC 的 -1 表示为 unavailable，不与真实零混淆。

starter 提供可编译骨架，8 项测试在测试类上使用 `@Disabled`；完成上述四个方法后移除标记。JvmSnapshot 的校验、列表复制与演示入口已提供。solution 启用全部测试。

```bash
mvn -B -pl exercises/jvm-basics/starter -am test
mvn -B -pl exercises/jvm-basics/solution -am verify
java -cp exercises/jvm-basics/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo
```

报告包含 PID、VM、Uptime (ms)、Available processors、Heap、Non-heap 和每个 GC 的累计计数/耗时。具体数值、GC 名称和数量由运行环境决定，不提供固定输出承诺。

## API 与测试边界

JvmSnapshot 校验正 PID、非负运行时间、至少一个可用处理器和非空白 VM 名称/版本，复制 GC 列表。MemoryUsage 自身校验 used、committed 和已定义 max 的大小关系；GC 计数与时间允许 -1，不接受更小负数。

8 项测试覆盖原始字节、未知/零上限、GC 未知与零的区别、列表复制、非法输入、实时采集基本约束、完整报告及 CLI 参数。固定样本用于精确断言；实时测试不要求特定 GC、内存大小、收集次数或耗时，不以测试制造 GC。

读取不同 MXBean 是多次观察，不是同一时刻的全局原子快照。GC 次数与时间也分别读取；不要据此拼出精确的跨指标因果关系。堆与非堆不是进程 RSS，不能相加冒充全部进程内存；undefined 不等于零或无限。

## 观察自身演示进程

终端一启动有界等待（无参数时立即退出）：

```bash
java -cp exercises/jvm-basics/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo --hold-seconds 30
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
