---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：网关转发公开目录条件请求

## 学习目标

用路由级头部白名单承接公开目录的条件 GET，且不改变 Web 详情、会话和个人进度接口。

## 前置知识

完成[网关路由与统一入口](./course-gateway.md)和[目录条件请求的响应契约](./catalog-validator-contract.md)。

## 真实问题场景

直接访问目录服务可以得到 ETag，但经网关访问却总是收到完整正文。网关按路由转发头部，旧的公开目录规则没有放行请求和响应的验证头。

## 请求与响应

| 网关入口 | 行为 |
| --- | --- |
| `GET /api/catalog/courses/{code}` | 向目录服务转发 `If-None-Match`，将 `ETag` 和状态码返回调用方 |
| `GET /api/courses/{code}` | 调用 Web，浏览器带的目录标签不会改变此入口的正文 |
| 登录和个人进度 | 保留现有会话头部规则，不转发目录 ETag |

公开入口收到匹配标签时会返回原样的 `304`，没有正文。网关不在这里缓存正文或生成标签。

## 可运行代码

使用 JDK 21 和 Node.js，从仓库根目录运行：

```bash
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution -am verify
node --test flagship-project/service-review/solution/review.test.mjs
```

联调启动真实目录与 Web JAR、网关进程。先检查公开详情的 `200`、ETag 和匹配后无正文的 `304`，再检查同一标签访问 Web 入口仍返回完整 `200`；最后验收目录停服和恢复时的进度行为。

## 动手练习

在网关 starter 完成 Route 的头部白名单，启用 GatewayTest；再补齐 service-review starter 的联调断言。验收时不要把所有代理头部一次性放行。

## 常见错误与排查

只转发响应 ETag，客户端仍无法在下一次请求中把它传回目录服务。只转发请求头，客户端拿不到首次响应的标签。若公开目录的条件请求仍返回 `200`，先分别检查首次响应和后续请求两侧的头部。

## 本章总结

条件请求要在整条链路上保留验证头。按路由转发，才能让公开目录和会话接口保持各自的契约。

## 下一步

在相同的网关和数据下[测量响应正文字节](./catalog-transfer-baseline.md)，把可观测收益与未测指标分开。
