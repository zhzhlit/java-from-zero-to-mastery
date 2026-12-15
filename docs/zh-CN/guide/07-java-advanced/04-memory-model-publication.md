---
title: 内存模型与安全发布
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-11-13"
---

# 内存模型与安全发布

## 目标与入口

- 区分可见性、原子性与业务状态一致性。
- 用不可变值与 volatile 引用发布完整目录，不在发布后修改内部 Map。
- 明确测试可观察的行为与语言规范提供的保证。

先完成[锁与复合状态](./03-locks-composite-state.md)。本章继续扩展同一模块，不新增依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency/starter)：补全 PublishedCourseCatalog.publish 与 snapshot，解释已有 volatile 与 synchronized 的职责。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency/solution)：完整实现、SafePublicationDemo 和 8 项新增测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency#readme)：输入、命令与边界。

```bash
mvn -B -pl exercises/advanced/concurrency/starter -am test
mvn -B -pl exercises/advanced/concurrency/solution -am verify
```

加入虚拟线程资源限流后模块共 49 项测试，starter 五个测试类各自禁用，完成后移除对应 `@Disabled`。

## 可见不等于整个操作原子

volatile 引用的写入与后续读取建立同步关系，使发布前的初始化对读取者可见；它不让 `version++` 或“检查再更新”自动成为一个操作。happens-before 描述允许的观察关系，不是根据日志时间先后猜测，规则见 [JLS 17.4.5](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.4.5)。

本例将版本和 Map 合成一个 Snapshot：先完整构造、复制并校验，再替换 current。若校验失败，旧引用与版本不变；多个发布者用同一 monitor 串行化，避免版本更新丢失。

```java
private volatile Snapshot current = new Snapshot(0, Map.of());

public synchronized Snapshot publish(Map<Long, String> courses) {
    Snapshot replacement = new Snapshot(Math.incrementExact(current.version()), courses);
    current = replacement;
    return replacement;
}
```

读者用局部变量捕获一次 snapshot，再读取版本及内容。若分别两次调用 snapshot，两个调用之间可以发生发布，不能把不同版本拼成一份状态。读方法不取得写入 monitor，但不承诺调度时限或观察到每个版本。

## 不可变与发布缺一不可

final 引用不使它指向的可变 Map 自动不可变。本例通过 Map.copyOf 隔离输入，键和值也是不可变的 Long/String；构造结束后不再修改快照，也不在构造期间泄露 this。

volatile 只负责发布引用，不能让发布后的普通 Map 修改自动安全。这里采取整体替换而不是原地修改，旧快照可以继续使用；长期保留旧版本也会保留其内存。

## 测试不能替代规范

8 项测试验证空目录、复制与不可修改、旧快照不变、错误替换不递增版本、两个写入者生成 200 个不同版本、并发读取不混合版本内容、值构造校验及独立实例。

测试使用开始协调，不在每次发布后用 latch 替代同步；但有限执行仍不覆盖全部合法调度。不能把“删除 volatile 后测试也通过”当成普通字段安全的证据，也不编写必须偶发失败的错误程序来证明内存模型。

演示中的 Future.get 本身也建立同步关系，输出只能说明示例路径正确，不能单独证明 volatile 的作用。sleep、yield 和多打印日志都不应作为发布协议。

## 下一步

这是 JVM 内的目录值发布，不是事件通知、数据库事务或跨进程缓存一致性。读者可以合法持有旧版本，不能承诺“永远最新”。下一步进入 [JVM 内存与运行时诊断](./05-jvm-memory-diagnostics.md)，再按[学习路线](../../roadmap/index.md)继续虚拟线程。
