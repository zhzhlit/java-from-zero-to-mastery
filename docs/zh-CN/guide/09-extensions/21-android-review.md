# Android 课程列表综合验收

[第 130 课](./19-android-binding.md)解绑旧视图时，模型仍在内存中。现在换一个场景：旧模型也不再使用，只能把一份状态快照交给新模型。新模型没有旧请求，若直接恢复 LOADING，就可能一直显示加载中。

## 保存画面，不保存任务

在 [配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/android) 中，为 CourseScreen 增加 saveState 和 restore：

- 没有活动请求时直接返回不可变的 State；正在加载时，保存刷新前的阶段和仍保留的列表。保存操作不改变原模型，也不通知视图。
- 恢复时创建新模型，只带入快照，不复制请求、渲染回调或执行器。拒绝手工传入的 LOADING 快照，因为无法恢复与之对应的任务。
- 新模型可以独立绑定视图、刷新和取消。另一个模型生成的请求标识即便晚到，也不能修改它。

例如空列表已经加载成功，用户刷新时保存状态。新模型应先显示 EMPTY；用户再次刷新并取消后，仍应恢复 EMPTY，而不是 IDLE 或 ERROR。

## 验收顺序

| 操作 | 检查结果 |
| --- | --- |
| 首次加载时保存 | 原模型仍是 LOADING，新模型是 IDLE |
| 刷新失败且保留旧列表，连续重试两次后保存 | 新视图首次渲染收到 ERROR 和旧列表 |
| 从 EMPTY 恢复，取消已排队的成功结果 | 执行排队回调后仍为 EMPTY |
| 再次刷新并收到旧模型的标识 | 仍等待当前结果，完成后显示新列表 |

对于真正的进程恢复，调用方还需要选择如何持久化快照、限制保存的数据量并处理过期内容。本课只验证快照语义，不提供 Android 持久化适配器，也不假设后台任务能跨进程继续。

## 运行练习

实现 starter 中两个入口，完成前四课并解除 CourseRecoveryTest 禁用。使用 JDK 21 运行：

```bash
mvn -B -pl exercises/extensions/android/starter -am test
mvn -B -pl exercises/extensions/android/solution -am test
```

每个模块应通过 24 项测试。新课同时检查加载、取消、绑定和恢复，而不依赖设备或计时器。
