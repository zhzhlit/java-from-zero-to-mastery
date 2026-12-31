# Android 课程列表的页面状态

打开课程列表时还没拿到数据，页面应该显示加载提示。服务器成功返回零门课程后，才应该显示“暂无课程”。两种情况下列表都为空，单靠列表长度无法区分。

## 把页面画面描述成数据

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/android)用 CourseScreen 保存页面模型。State 只包含阶段和标题列表，不持有 Activity 或 View。页面每次拿到快照后，根据同一份数据决定列表和提示的内容。

| 阶段 | 进入条件 | 标题列表 |
| --- | --- | --- |
| IDLE | 尚未请求 | 空 |
| LOADING | 开始首次加载或刷新 | 保留上次结果 |
| CONTENT | 成功且有课程 | 换成新列表 |
| EMPTY | 成功但没有课程 | 清空旧列表 |
| ERROR | 当前请求失败 | 保留上次结果 |

刷新失败并不代表课程被删除。如果还有旧内容，可以继续展示列表，同时提示刷新失败。State 用 List.copyOf 保存标题快照，避免数据源复用可变列表时改掉已经交给页面的结果。

## 两次刷新，谁的结果有效？

```java
var screen = new CourseScreen();
var first = screen.refresh();
var second = screen.refresh();
screen.succeed(second, List.of("Java", "SQL"));
screen.fail(first);
```

最终仍应展示 Java 和 SQL。每次 refresh 创建一个新的 Request 对象，用对象身份识别当前请求。只有当前请求能更新页面，成功或失败后立即清除它。这样旧页面的请求、过期结果和同一请求的重复回调都无法覆盖最新状态。

在 Android 页面中，耗时读取应在后台执行，完成后将结果送回界面线程，再调用 succeed 或 fail。这里假设所有模型操作在同一个线程串行执行。忽略过期结果不会取消后台工作，也不能代替线程同步。

## 练习与验证

在 starter 实现三个状态转换方法，解除 CourseScreenTest 禁用。测试直接控制回调先后顺序，不需要网络和计时器。

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

使用 JDK 21。重点对比两个操作：已有课程时刷新失败，旧列表应保留；重试成功但返回空列表，旧内容必须清除。本课只验证 JVM 上的页面逻辑，不涉及 Android 控件渲染。
