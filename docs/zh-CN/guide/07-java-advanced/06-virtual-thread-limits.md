---
title: 虚拟线程与资源限流
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-27"
---

# 虚拟线程与资源限流

## 目标与入口

- 用 Java 21 正式虚拟线程 API 执行任务，不开启 preview。
- 分离任务并发数量与共享资源容量。
- 正确处理等待中断、失败归还和取消后仍在执行的任务。

先完成 [JVM 内存与运行时诊断](./05-jvm-memory-diagnostics.md)和[并发基础](./01-concurrency-basics.md)。本章扩展 concurrency-basics，不新增依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency/starter)：补全 ResourceLimitedTasks.wrap。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency/solution)：完整实现、VirtualThreadDemo 与 8 项新增测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency#readme)：完整 API 约定及取消边界。

```bash
mvn -B -pl exercises/advanced/concurrency/starter -am test
mvn -B -pl exercises/advanced/concurrency/solution -am verify
java -cp exercises/advanced/concurrency/solution/target/classes io.github.javamastery.exercises.concurrency.VirtualThreadDemo
```

模块现在共 49 项测试，starter 五个测试类分别禁用。完成本章方法后启用对应 ResourceLimitedTasksTest；运行演示还需要前面已完成的 BatchTaskRunner。

## 不再为每个等待占用一个平台线程

虚拟线程由 JVM 调度到承载的平台线程上，适合大量以阻塞等待为主的任务；它不让计算代码本身更快，也不增加 CPU 核数。newVirtualThreadPerTaskExecutor 为每个任务创建虚拟线程，并不维护一个固定大小的虚拟线程池。

本例保留同步 Callable 写法，通过 Thread.currentThread().isVirtual 验证执行线程，继续使用 BatchTaskRunner 收集结果；不引入结构化并发预览 API，也不把 CompletableFuture 当作虚拟线程开关。

```java
var resources = new ResourceLimitedTasks(2);
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    var result = new BatchTaskRunner(executor).run(
            List.of(resources.wrap(() -> Thread.currentThread().isVirtual())),
            Duration.ofSeconds(3));
}
```

针对本项目的 Java 21 基线，持有 synchronized 时发生长时间阻塞可能固定承载线程，应先定位实际阻塞再调整，不能据此删除所有 synchronized。不要把 ThreadLocal 当作昂贵连接的通用缓存，每任务一线程会放大资源副本数量。规则及版本边界见 [Java 21 虚拟线程指南](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html)。

## 资源许可覆盖真正的使用区间

假设下游只允许两个并发操作，即使创建了八个虚拟线程，也只能让两个进入受保护的同步任务体。所有调用者共享同一个 ResourceLimitedTasks；每个任务各建一个实例不能限住同一个资源。

```java
permits.acquire();
try {
    return task.call();
} finally {
    permits.release();
}
```

如果 acquire 被中断，尚未获得许可，就不能 release。获取后，无论正常返回、异常还是 Error，都在真正退出时归还。公平 Semaphore 只提供其获取点的排队规则，不承诺任务完成顺序；BatchTaskRunner 的返回顺序仍来自输入列表。

wrap 只生成包装器，不立即运行，也不替原任务保证线程安全；重复调用同一 Callable 每次都要取许可。同一个实例可以跨执行器共享资源上限，但不提供跨 JVM 的限制。若 task.call 启动异步工作就返回，许可不能覆盖那个后台工作；受保护范围应包含完整的资源占用周期。

## 取消并不等于资源已经空闲

仍未取得许可且在 acquire 中响应中断的任务不会进入原任务体；取消与取得许可并发时，不能保证任务从未开始。已经运行的任务收到中断请求后，可能还在释放连接或执行清理。Future 已取消不代表任务体已经退出，也不证明没有副作用。提前归还会让新任务与尚未退出的旧任务同时使用资源，突破容量约束。

测试刻意在观察中断后暂时保留任务体，验证后续任务仍不能完成，再显式释放并等待退出；这是测试取消边界的协调手段，不是生产中忽略中断的示例。所有 gate 都在 finally 释放，不靠 sleep 或反复随机运行触发竞争。

BatchTaskRunner 的批次预算包含任务内部等待许可的时间，但 ExecutorService.close 仍会等待任务结束。生产 I/O 必须设置自己的超时并处理取消；虚拟线程不提供事务回滚或有界关闭保证。

## 范围与复习

资源并发限流不同于每秒请求速率限制。等待许可的虚拟线程、排队请求及载荷仍占内存，单批 1000 项也不能限制多个调用的累计流量。本例没有入站背压、生产容量选型、递归许可获取、性能基准或真实数据库连接池。

8 项测试覆盖虚拟线程与有序结果、三许可下的重叠上限、异常/Error 归还、获取前中断、等待取消、运行取消、跨执行器共享及延迟执行校验。测试观察有限调度，不证明公平性或更高吞吐量。

1. 为什么虚拟线程不能替代数据库连接池上限？
2. acquire 应放在 try/finally 的什么位置？
3. Future.cancel 返回 true 后为什么仍不能提前归还资源？
4. 每个请求创建一个限流器会有什么问题？
5. 为什么批次超时不保证外层 close 立刻返回？

- [Semaphore API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Semaphore.html)
- [虚拟线程执行器 API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Executors.html#newVirtualThreadPerTaskExecutor())

下一步进入 [Java 模块化与依赖边界](./07-java-module-boundaries.md)，继续按[学习路线](../../roadmap/index.md)推进。
