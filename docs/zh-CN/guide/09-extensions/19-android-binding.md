# Android 页面重建与状态绑定

[上一课](./18-android-loader.md)把后台结果送回界面线程。如果结果还在排队时，旧页面已销毁，新页面尚未创建，结果应该交给谁？

先更新 CourseScreen 中的状态，等新视图绑定后再显示。前提是页面重建期间仍保留同一个模型实例。本课用 JVM 测试模拟这个过程，不涉及进程被终止后的恢复。

## 请求和视图分别管理

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/android)只允许一个视图接收通知。bind 在界面线程同步交付当前快照，再返回一个 Runnable 用于解绑。页面销毁时必须调用它，释放模型持有的回调引用。

```java
var screen = new CourseScreen();
var detach = screen.bind(state -> System.out.println(state.phase()));
var request = screen.refresh();                  // 旧视图收到 IDLE、LOADING
detach.run();
screen.succeed(request, List.of("Java"));       // 暂无视图，模型仍保存结果
var detachNew = screen.bind(state -> System.out.println(state.titles()));
detachNew.run();                                // 新视图绑定时已收到 [Java]
```

请求标识决定结果是否有效，绑定标识决定谁能接收通知。解绑不能清除请求，新绑定也不需要重新发起加载。即便两次传入相同的 Consumer，也要为每次绑定创建独立标识，旧的解绑动作只能移除自己的绑定。

## 先完成状态更新，再通知视图

1. 每次刷新先保留本次请求对象，再发布 LOADING，最后返回本次对象。
2. 成功或失败时忽略过期请求。对有效结果，先清除当前请求，保存新状态，再调用渲染回调。否则回调中刚发起的新请求可能被旧请求清除。
3. 没有视图时仍更新状态。首次渲染若抛出异常，调用者还没拿到解绑动作，应清理这次绑定并原样抛出异常。

CourseLoader 不保存视图引用。已经放进界面队列的任务只需把结果交给模型，不能捕获旧页面的渲染方法。

## 练习与验证

完成前两课，在 starter 中实现 CourseScreen.bind，调整 refresh、succeed 和 fail 的通知顺序，解除 CourseBindingTest 禁用。

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

使用 JDK 21。重点观察两条时间线：结果在两个视图之间返回，新视图应立即显示内容；结果在新视图绑定之后返回，新视图应先收到加载状态，再收到结果。两种情况下旧视图都不能继续收到通知。
