# 主项目实战：课程分页查询

按 [Vue 课程工作台](./course-manager-ui.md) 启动前后端。把「每页」改为 1，观察浏览器的网络请求：第一次只读一门课程，点击「加载更多」才读取第二门。

## 为什么增加一个接口

旧的 `GET /api/courses` 返回数组，直接改成带总数的对象会破坏已有调用方。新接口使用两段路径，不占用课程编号：

```http
GET /api/courses/catalog/pages?page=2&size=1
```

响应中的 `items` 是本页课程，`page` 和 `size` 是请求页码和每页容量，`total` 是所有课程的数量。默认从第 1 页开始，每页 10 条，最多 50 条。

## 实现练习

1. 在后端 starter 的 `CourseService` 中计算偏移量 `(page - 1L) * size`。第 2 页每页 1 条时跳过 1 条。先转成长整数，避免大页码相乘溢出。
2. 用 `CourseRepository` 按唯一课程编号排序，再执行 `LIMIT ? OFFSET ?`，另查总数。两次查询不保证同一快照，目录频繁增删时可能跨页重复或遗漏。
3. 在前端 `src/starter/api.ts` 实现 `page`，保留请求取消信号。第一页替换目录，后续页追加，成功后才更新页码。课程详情仍按地址中的编号读取。

## 验收

- 请求第 0 页、非整数页码或每页 51 条，应返回 400 和 `invalid_page`。超过末页应返回 200、空数组和实际总数。
- 断网后加载第二页，第一页和当前详情应保留。恢复网络并重试，第二门课程只出现一次，末页不再显示加载按钮。
- 打开 `#/courses/JAVA-CORE` 后切换到每页 1 条，即使第一条是另一门课程，详情也不应切换。

在仓库根目录运行参考实现测试：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am test
npm test --prefix flagship-project/course-manager-ui
```

下一步：[登录与个人进度](./learner-sessions.md)。
