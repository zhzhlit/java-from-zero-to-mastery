# 主项目实战：微服务拆分复盘

拆出[目录](./catalog-service.md)、引入[受控重试](./catalog-resilience.md)和[课程网关](./course-gateway.md)后，学习者还能否看到相同的课节？目录不可用时，已打开课程的学习者还能不能保存进度？本课用同一组课程数据验证这两个问题。

## 谁拥有数据

| 职责 | 单体模式 | 拆分模式 |
| --- | --- | --- |
| 公开详情 | Web 从 H2 读取，按需使用 Redis | 目录服务提供独立只读快照，Web 可以远程读取 |
| 列表、分页、检索 | Web 使用 H2 和 Lucene | 保持不变，不依赖目录在线 |
| 完成课节 | Web 校验课程与课节并写入 H2 | 仍在 Web 内完成，避免跨服务事务 |
| 会话与入口 | 工作台访问 Web | 网关转发到 Web，目录不接收会话信息 |

目录能独立发布，故障也能隔离，但同一课程现在有两份表示。静态快照若漏掉一节课，两个接口都可能返回 200，页面却展示不同内容。因此需要比较完整 JSON，包括课节顺序、编号和时长。

## 运行演练

在仓库根目录使用 JDK 21 和 Node.js 22 运行：

```bash
mvn -B -pl flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution,flagship-project/course-gateway/solution -am clean verify
node --test flagship-project/service-review/solution/review.test.mjs
```

脚本先启动单体模式的 Web，获取 `JAVA-CORE` 详情后关闭它。接着启动目录、另一份 Web 和网关。拆分模式使用新的 H2 内存库，关闭本地降级。只在目录停服和恢复期间保留同一个 Web 进程。

| 阶段 | 验收证据 |
| --- | --- |
| 正常 | 网关的 Web 详情和公开目录详情都与单体基线相同，初始完成列表为空 |
| 仅停止目录 | 公开目录返回 502，Web 详情返回 503 |
| 停服期间写进度 | 标记 core-oop 完成，返回 204；重新读取进度只包含该课节 |
| 原端口重启目录 | 两条详情路径都恢复并与基线一致；进度与停服期间写入后完全相同 |

成功只证明固定样本的契约与目录故障隔离，不证明 Web 重启后的持久化、真实账号隔离、分布式事务或生产可用性。若开启本地降级，Web 详情可能返回 200，此时要额外验证来源头，不能把回退当成恢复。

## 编写 starter

在 `flagship-project/service-review/starter/review.mjs` 中实现 `reviewSplit`。脚本已提供以下参数：

- `original` 是单体返回的 `{ status, body }`。
- `send(path, options)` 通过网关发起请求，返回状态和 200 响应的 JSON。用 `/api/courses/JAVA-CORE` 与 `/api/catalog/courses/JAVA-CORE` 比较两条路径。
- `await stopCatalog()` 和 `await restartCatalog()` 负责停服与原端口恢复，不要额外等待固定秒数。

向 `/api/courses/JAVA-CORE/lessons/core-oop/progress` 发送 PUT，内容类型为 `application/json`，正文为 `{"completed":true}`。从 `/api/courses/JAVA-CORE/progress` 读取 `completedLessonIds`。按表逐项断言后，解除 starter 测试的 `test.skip`：

```bash
node --test flagship-project/service-review/starter/review.test.mjs
```

## 拆分决策

如果课程标题每天调整，谁负责将变更同步到目录？当两个数据源发生分歧时，应以哪个为准？如果团队无法明确回答，优先保留单体读取路径。独立扩缩容和故障隔离的收益需要抵消额外网络调用、数据同步与部署维护成本。
