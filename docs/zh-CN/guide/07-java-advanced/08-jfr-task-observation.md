---
title: JFR 事件与性能观察
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-27"
---

# JFR 事件与性能观察

## 目标与入口

- 用 JDK Flight Recorder 记录自身同步任务，不启动外部采集或强制 GC。
- 从可信录制文件读取事件，区分次数、失败数与经历时间。
- 解释采集范围和测量开销，不从一次演示推出性能优劣。

先完成 [Java 模块化与依赖边界](./07-java-module-boundaries.md)和 [JVM 内存与运行时诊断](./05-jvm-memory-diagnostics.md)。本章扩展 jvm-basics，使用 Java 21 自带 jdk.jfr，不新增依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm/starter)：补全 ObservedTasks.call 和 TaskObservationSummary.read。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm/solution)：真实录制、流式汇总、演示和 8 项新增测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm#readme)：字段、命令和隐私边界。

```bash
mvn -B -pl exercises/advanced/jvm/starter -am test
mvn -B -pl exercises/advanced/jvm/solution -am verify
java -cp exercises/advanced/jvm/solution/target/classes io.github.javamastery.exercises.jvm.TaskObservationDemo
```

模块共 16 项测试；starter 两个测试类分别禁用，完成后启用对应类。需要支持 JFR 的完整 JDK 21，不把无法录制伪装成测试通过。

## 自定义事件记录什么

CourseOperationEvent 继承 Event，用固定事件名 io.github.javamastery.CourseOperation 标识。自定义载荷仅为操作名和 succeeded；操作名来自枚举的 name 字符串。JFR 不会按本例需要保存任意 enum 对象，因此不直接把枚举作为事件字段。

事件默认禁用，由记录器显式启用，阈值设为零便于观察短任务；本例不请求调用堆栈。不会记录任务输入、返回内容或异常消息，但文件仍可能包含线程及 JVM 元数据。必须先审查再共享，不能因为自定义字段少就断言 JFR 无敏感数据。

观察器校验输入后 begin，执行同步 task.call；正常返回才标记 succeeded，无论结果为 null、false 还是其他值。此标记只表示调用正常返回，不证明业务成功或事务提交。finally 中 end，再通过 shouldCommit 检查是否提交。任务异常与 Error 在正常记录路径下继续向调用方传播，不重试、不转换成成功。

```java
event.begin();
try {
    T result = task.call();
    event.succeeded = true;
    return result;
} finally {
    event.end();
    if (event.shouldCommit()) {
        event.commit();
    }
}
```

观察器不管理 Recording。事件未启用也仍然执行任务；task.call 返回后才完成的异步工作不在此计时范围。相关语义见 [Event API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/Event.html)。

## 录制文件属于本次演示

演示无参数运行，创建新的临时目录并打印实际路径。只显式启用本例事件，不加载 default/profile 配置；完成两个教学任务后 stop、dump、close 自己创建的记录器，不接管其他录制。

输出中的观察次数应为 2、失败数为 0，耗时不是固定值。用实际文件路径替换下面的占位路径：

```bash
jfr summary /actual/path/course-operations.jfr
jfr print --events io.github.javamastery.CourseOperation /actual/path/course-operations.jfr
```

2 MiB 设置是记录保留策略，不是磁盘配额，也不保证 dump 文件小于此值。文件系统错误直接暴露，不能靠吞异常继续声称采集成功。API 生命周期见 [Recording](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/Recording.html)，查看命令见 [jfr](https://docs.oracle.com/en/java/javase/21/docs/specs/man/jfr.html)。

## 汇总不是性能结论

TaskObservationSummary 用 RecordingFile 顺序读取，只累计本事件类型；保留 count、failures、总时长和最长时长，其他事件忽略。零匹配事件得到零摘要，不代表整个应用没有执行任务。只读可信且事件结构一致的文件，损坏或缺失文件的 I/O 错误向调用方传播。

事件时长是围绕任务的经历时间，不是纯 CPU 时间。多个任务并发时，总时长可以大于录制窗口；阈值、窗口、保留策略或丢失事件也会改变统计覆盖率。同 JVM 的其他线程也可提交同类型事件，因此这不是按请求隔离的追踪系统。

一次任务慢，可能与首次加载、JIT、GC、调度、I/O、锁等待或采集本身有关。不能只看总时长就宣布虚拟线程、某种集合或某个算法更快。本章不做基准测试、百分位统计、火焰图、自动优化或生产默认采样配置。

## 测试与复习

8 项新增测试启动真实 Recording，使用 JUnit 临时文件，验证返回与失败语义、禁用时继续执行、空/无关事件、输入及摘要边界、坏文件和字段范围。聚合耗时与同一文件中的原始事件对照，不断言固定纳秒值或“必须慢于某阈值”；不 sleep、不制造 OOM、不强制 GC。

1. shouldCommit 为 false 时，业务任务是否还应执行？
2. 为什么只保存固定操作名，不保存异常消息或返回值？
3. 为什么总事件时长可能大于录制窗口？
4. 零匹配事件为什么不证明零业务调用？
5. 单次高耗时还需要哪些证据才能定位根因？

- [RecordingFile API](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.jfr/jdk/jfr/consumer/RecordingFile.html)

下一步进入 [Java 高级综合复盘](./09-advanced-basics-review.md)，继续按[学习路线](../../roadmap/index.md)推进。
