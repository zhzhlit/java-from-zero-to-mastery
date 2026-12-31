---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：目录换版与回退联调

## 学习目标

通过真实的三服务进程，验证目录内容改变时旧标签失效、Web 更新远端快照，以及目录回退后进度仍保留。

## 前置知识

完成[启动时加载外部目录快照](./catalog-external-snapshot.md)、[目录客户端重新验证](./catalog-revalidation.md)和[网关转发公开目录条件请求](./gateway-conditional-get.md)。

## 真实问题场景

换版时如果目录和 Web 一起重启，Web 的旧快照也被清空，就无法验证客户端会不会继续使用旧正文。联调只重启目录，保持网关和已读过旧版本的 Web 进程运行。

## 验收步骤

| 阶段 | 可观察结果 |
| --- | --- |
| 启动内置目录 | 公开入口获得 v1 标签；Web 读过 v1；通过 Web 保存一项进度 |
| 目录停服 | Web 仍运行，但详情返回 `503`，不会把缓存冒充实时结果 |
| 加载外部 v2 快照 | 带 v1 标签的公开请求收到 `200` 和新版标签；Web 详情更新；v2 标签随后命中 `304` |
| 恢复内置 v1 | 带 v2 标签的公开请求收到 v1 正文，标签与首次相同；Web 回到 v1，进度未改变 |

## 可运行代码

使用 JDK 21 和 Node.js，从仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution -am verify
node --test flagship-project/service-review/solution/review.test.mjs
```

联调自行创建临时目录和 v2 数据文件，用同一端口重启目录，但不重建应用或清空 Web 内存。两项联调应通过；一道验证旧的条件请求和停服恢复，一道验证换版与回退。

## 动手练习

在 service-review 的 starter 实现 `reviewCatalogRollover` 后启用对应测试。每次检查新旧标签时，也要比对正文和状态码，不能只比较标签字符串。

## 最佳实践及边界

这是单实例演练，有意验证停服窗口，不代表无中断滚动发布。进度保留由同一个 Web 进程及其本地数据负责，目录换版不写进度。

## 面试与复习题

为什么恢复到旧数据时可以复用旧标签？为什么本机联调不应在每次目录换版时顺手重启 Web？

## 本章总结

让已持有旧数据的消费者跨过更新和回退，才能验证缓存、服务和用户状态的实际交互。

## 下一步

在停服务之前用[离线预检命令](./catalog-offline-check.md)检查即将部署的文件。
