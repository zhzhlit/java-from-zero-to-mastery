# Android 刷新取消与状态回退

[上一课](./19-android-binding.md)中，旧视图解绑后后台请求仍然有效。用户主动取消刷新则不同：即使结果已经进入界面队列，这次请求也不能再更新页面。

## 回到哪个状态？

假设课程列表已经显示 Java，刷新失败后页面提示错误，但仍保留 Java。用户点了两次重试，然后取消最新的一次。此时应恢复 ERROR 和原列表，不应停在 LOADING，也不能只看标题数量推断为 CONTENT。

```java
var screen = new CourseScreen();
screen.succeed(screen.refresh(), List.of("Java"));
screen.fail(screen.refresh());
var first = screen.refresh();
var second = screen.refresh();
screen.cancel(first);   // 旧请求不影响当前加载
screen.cancel(second);  // 恢复 ERROR 和 Java
```

在 [CourseScreen](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/android) 中，只在没有活动请求时保存刷新前的阶段。刷新本来就保留旧标题，因此不必另存一份列表。取消当前请求时，先清除活动标识，再发布恢复后的快照。重复取消、取消旧请求或取消已经完成的请求都不发送通知。

## 两个队列，两个检查点

CourseLoader.refreshCancellable 在界面线程启动刷新，返回一个也要在界面线程调用的 Runnable。每个请求有自己的取消标记。

| 取消时机 | 预期行为 |
| --- | --- |
| 后台任务还在排队 | 任务开始时检查标记，已取消就不读取数据 |
| 已经开始读取 | 不强制中断读取，立即让页面上的请求失效 |
| 成功或失败回调已排队 | 回调执行时由 CourseScreen 再检查请求身份 |
| 结果已经显示 | 保留已完成的结果 |

后台线程只读取跨线程可见的标记，例如 AtomicBoolean。模型状态仍由界面线程独占。只检查标记不能解决所有情况：后台刚检查完，用户仍然可以取消，所以最终的身份检查不可省略。也不要为取消单次请求关闭共享线程池。

## 练习与验证

在 starter 中补齐两个取消入口，保留原有 refresh 的行为。可让普通刷新复用可取消加载流程，忽略返回的取消动作。完成前面三课并解除 CourseCancellationTest 禁用后，使用 JDK 21 执行：

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

关注两个不同的断言：取消排队任务后数据源根本没有被调用；取消已返回的任务后，即使继续执行界面回调，恢复的状态也不会被改变。
