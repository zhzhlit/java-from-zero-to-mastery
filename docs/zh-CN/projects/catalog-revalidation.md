---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 主项目实战：目录客户端重新验证

## 学习目标

将目录响应的 ETag 和已验证正文成对保存，让 Web 服务处理远端 `304`，但不把缓存当作独立的可用性策略。

## 前置知识

完成[课程详情的条件 GET](./catalog-conditional-get.md)和[目录调用超时、重试与降级](./catalog-resilience.md)。

## 真实问题场景

目录服务有了条件 GET，Web 客户端若不保存标签和正文，每次仍会拿到完整 JSON。只保存标签则无法处理无正文的 `304`。

## 原理与设计思想

按规范化课程编号保存最近使用的最多 128 个远端快照。每个请求在发出前捕获一对标签与正文。另一线程即使在等待期间更新了缓存，这个请求收到 `304` 时仍使用自己发送标签时对应的正文。缓存锁只保护本地状态，不覆盖 HTTP 调用。

| 远端结果 | Web 的行为 |
| --- | --- |
| `200` 且正文有效 | 返回新正文；有可用标签且未声明 `no-store` 时保存这对数据 |
| `304` 且本次请求带标签 | 复用本次请求对应的正文；Web 对外仍返回完整详情 |
| `304` 但没有可复用的正文 | 返回 `503`，暴露远端协议异常 |
| `404` | 清除该次请求观察到的快照，保留不存在语义 |
| 超时或服务不可用 | 沿用现有重试和显式本地降级规则，不直接返回旧远端快照 |

## 动手练习

完成 `flagship-project/course-manager-web/starter` 的 CatalogClient 后启用 CatalogRevalidationTest。使用 JDK 21，从仓库根目录运行：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am -Dtest=CatalogRevalidationTest,CatalogClientTest -Dsurefire.failIfNoSpecifiedTests=false test
```

测试启动临时 HTTP 服务，验证实际发送的标签、`304` 复用、`404` 后清除、`no-store` 和远端故障行为。

## 常见错误与排查

不要在收到 `304` 后重新按课程编号取缓存，那时缓存可能对应另一个标签。不要缓存本地降级结果，也不要把远端的 `304` 直接转发到未发送对应标签的浏览器。

## 本章总结

条件请求可减少跨服务传输，但只有远端确认版本未变化时才复用正文。可用性仍由超时、重试和降级规则负责。

## 下一步

检查 [`304` 的响应标签与并发顺序](./catalog-validator-contract.md)，避免把错误响应当成有效确认。
