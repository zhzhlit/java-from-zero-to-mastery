# Android 课程列表练习

[第 128 课：页面状态](../../../docs/zh-CN/guide/09-extensions/17-android-state.md)

在 JDK 21 上练习 Android 页面背后的 Java 逻辑。这里不构建 APK，不需要模拟器或 Android SDK。

在 starter 中完成 CourseScreen 的 refresh、succeed、fail，移除 CourseScreenTest 的禁用标记。从仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

五项测试应全部通过。额外检查：首次失败与刷新失败有哪些相同点？为什么不能仅凭列表为空就展示“暂无课程”？
