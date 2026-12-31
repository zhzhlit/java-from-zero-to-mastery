# Android 后台加载与界面回调

[上一课](./17-android-state.md)直接调用 succeed 和 fail。这次让 CourseLoader 负责请求从发出到返回的过程。页面仍只读取 CourseScreen.state()，不用知道数据来自文件还是网络。

## 两个执行位置

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/android)向加载器传入两个 Executor。worker 接收后台任务，ui 把回调排回界面线程。Executor 是提交任务的接口，不保证自动切换线程；调用方必须提供真正异步的后台执行器和串行的界面执行器，并负责它们的生命周期。

1. 在界面线程调用 refresh，立即通过 screen.refresh() 获取本次请求对象，让页面进入 LOADING。
2. 在后台任务中调用 source.load()。成功时趁数据仍归本任务使用，立即用 List.copyOf 固定结果。若等界面回调执行时才复制，数据源可能已清空原列表。
3. 把成功或读取失败的回调交给 ui。回调捕获这一次的请求对象，不读取某个可被下一次刷新覆盖的共享字段。由 CourseScreen 在回调执行时判断请求是否仍然有效。

例如首次刷新读取较慢，第二次刷新先显示了 Java。首次刷新稍后报告离线时，旧请求已经失效，不能让错误提示覆盖刚显示的结果。

## 区分失败位置

| 失败点 | 处理 |
| --- | --- |
| 后台执行器拒绝提交 | 当前仍在界面线程，直接调用 screen.fail，避免一直加载 |
| 数据源抛出 IOException | 从后台向 ui 提交失败回调，保留已有内容 |
| 数据源出现编程错误 | 让异常暴露给执行器，不能伪装成网络失败 |

本课假设 ui 在任务运行期间持续接收回调。不要在后台线程直接修改页面状态，也不要在界面线程等待后台任务结束。

## 可重复的乱序测试

完成 starter 的 CourseLoader，解除 CourseLoaderTest 禁用。测试用两个 ArrayDeque 保存任务，手工决定执行顺序：

```java
loader.refresh();
loader.refresh();
worker.removeLast().run();  // 第二次请求先完成
worker.removeFirst().run();
ui.remove().run();          // 显示第二次请求的结果
ui.remove().run();          // 第一次请求已过期
```

在仓库根目录用 JDK 21 执行：

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

这组 JVM 测试验证任务交给了哪个队列、何时更新状态，不验证 Android 设备上的真实线程调度。
