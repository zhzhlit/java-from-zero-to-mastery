# Android 课程列表练习

[第 128 课：页面状态](../../../docs/zh-CN/guide/09-extensions/17-android-state.md)

在 JDK 21 上练习 Android 页面背后的 Java 逻辑。这里不构建 APK，不需要模拟器或 Android SDK。

在 starter 中完成 CourseScreen 的 refresh、succeed、fail，移除 CourseScreenTest 的禁用标记。从仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

五项测试应全部通过。额外检查：首次失败与刷新失败有哪些相同点？为什么不能仅凭列表为空就展示“暂无课程”？

## 后台加载

[第 129 课](../../../docs/zh-CN/guide/09-extensions/18-android-loader.md)把 CourseScreen 接到后台数据源。完成 starter 中的 CourseLoader.refresh，解除 CourseLoaderTest 禁用。沿用上面的命令，两课合计 10 项测试。重点检查旧请求晚到、源列表被复用以及任务提交失败。

## 页面重建

[第 130 课](../../../docs/zh-CN/guide/09-extensions/19-android-binding.md)在同一个 CourseScreen 上交替绑定两个视图。完成 bind 和状态通知，解除 CourseBindingTest 禁用，再运行上面的命令。三课合计 15 项测试。

## 取消刷新

[第 131 课](../../../docs/zh-CN/guide/09-extensions/20-android-cancel.md)区分视图解绑和用户主动取消。完成 CourseScreen.cancel 与 CourseLoader.refreshCancellable，解除 CourseCancellationTest 禁用。四课合计 20 项测试。

## 状态恢复与综合验收

[第 132 课](../../../docs/zh-CN/guide/09-extensions/21-android-review.md)实现 CourseScreen.saveState 和 restore，解除 CourseRecoveryTest 禁用。五课合计 24 项测试。
