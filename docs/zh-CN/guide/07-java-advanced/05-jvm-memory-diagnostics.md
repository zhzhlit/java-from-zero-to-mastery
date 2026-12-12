---
title: JVM 内存与运行时诊断
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-27"
---

# JVM 内存与运行时诊断

## 目标与入口

- 分清 used、committed、max，正确处理未定义值。
- 使用 JDK 管理接口读取自身 JVM，不依赖固定收集器或输出格式。
- 用实际 PID 进行有限诊断，区分观察、推测和结论。

先完成[内存模型与安全发布](./04-memory-model-publication.md)。本章新增独立 jvm-basics 模块，不新增第三方运行时依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm/starter)：补全 capture、describeMemory、usedFraction、format。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm/solution)：完整实现、JvmMemoryDemo 与 8 项测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm#readme)：命令、输入与诊断边界。

```bash
mvn -B -pl exercises/advanced/jvm/starter -am test
mvn -B -pl exercises/advanced/jvm/solution -am verify
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo
```

starter 测试类已禁用；完成后移除 `@Disabled`。不通过制造 OOM 或强制 GC 检验实现。

## 内存数值不能混用

[MemoryUsage](https://docs.oracle.com/en/java/javase/21/docs/api/java.management/java/lang/management/MemoryUsage.html) 的四个字段都以字节为单位：init 是启动时请求的初始量，used 是当前使用量，committed 是 JVM 已保证可用的量，max 是已定义时的最大量。init 和 max 的 -1 表示未定义；committed 可以随运行变化。

对于单份 MemoryUsage，used 不大于 committed，已定义的 max 不小于 committed。max 不是操作系统保证未来一定可分配的内存。只有 max 大于零才计算 used/max；未知或零上限不能伪装为 0% 使用率。

```java
MemoryUsage sample = new MemoryUsage(32, 64, 128, 256);
// used/max = 0.25，所有样本数值均为字节。
```

堆主要承载对象分配，非堆包含 JVM 管理的其他内存区域。两者不能涵盖全部本地分配、线程栈等开销，更不等于进程 RSS。Java 内存模型讨论线程观察规则，本章内存指标讨论运行时资源，不能混为一个概念。

## 采集是观察，不是事务

ManagementFactory.getMemoryMXBean 提供堆与非堆 MemoryUsage；getRuntimeMXBean 提供 VM 信息和运行时间。GC MXBeans 提供累计次数与时间，但可能报告 -1 表示不可用，真实零仍必须显示为零。收集器名称、数量及行为随 JVM 配置变化。

JvmSnapshot 将这些值和复制后的不可变 GC 列表放在一起，方便保留报告；但多次 bean 调用并非全局原子采样，同一收集器的计数和时间也可能来自不同观察时点。对象不可变，不等于被观察系统在采集期间没有变化。

单次占用高、GC 次数多或累计时间大都不能单独证明内存泄漏或某个收集器更差。诊断需要连续观察、负载背景和其他证据，本章不提供自动调优结论。

## 只诊断明确的目标

运行演示并保留 30 秒：

```bash
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.JvmMemoryDemo --hold-seconds 30
```

在另一终端将 PID 替换为报告中的实际进程号：

```bash
jcmd PID VM.version
jcmd PID GC.heap_info
```

[jcmd 文档](https://docs.oracle.com/en/java/javase/21/docs/specs/man/jcmd.html)要求同机器且有效用户/组一致。目标必须是自己启动的演示，不使用 0 或主类匹配所有进程；attach 被限制时保留错误并检查环境，不换成无关进程。以上诊断不请求强制 GC 或堆转储，但仍有诊断开销，不应无限循环执行。

GC.heap_info 输出随实现变化，不在代码中解析文本。本章不会运行 GC.run、GC.heap_dump，也不收集其他应用的命令行或数据。堆转储可能含密码、令牌及业务数据，不是默认可公开的教学材料。

## 验证与复习

8 项测试用固定样本验证精确格式和边界，再对真实 JVM 只断言可移植约束。不作固定堆大小、GC 名称或收集次数断言，也不用 sleep 等待 GC“应该发生”。演示等待仅为人工诊断保留进程，限 1 到 60 秒。

1. max 为 -1 时为什么不能报告使用率为零？
2. 两次采集的 used 下降能否单独证明没有泄漏？
3. 不可变 JvmSnapshot 为什么仍不是原子采样？
4. 为什么堆与非堆相加不等于进程 RSS？
5. attach 失败时，应先检查哪些目标和权限条件？

下一步进入[虚拟线程与资源限流](./06-virtual-thread-limits.md)，继续区分并发任务数量与资源容量。
