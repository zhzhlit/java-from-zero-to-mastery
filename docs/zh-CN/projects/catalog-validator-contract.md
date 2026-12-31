---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：目录条件请求的响应契约

## 学习目标

处理与请求不匹配的 `304`，并验证并发刷新不会将一个标签绑定到另一版正文。

## 前置知识

完成[目录客户端重新验证](./catalog-revalidation.md)。

## 真实问题场景

请求 A 带着 v1 的标签出发，在它等待期间，请求 B 收到了 v2 的完整响应。若 A 收到 v1 的 `304` 后直接从全局缓存取正文，可能错误地拿到 v2。另一种情况是后端误回了 v2 的 `304`，此时 A 没有可匹配的正文。

## 原理与设计思想

为每次请求保存发出时的标签和正文；收到 `304` 后，只核对这一对数据。[If-None-Match 使用弱比较](https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.2)，因此只忽略 `W/` 前缀，不改变引号内的内容。本项目的上游会在 `304` 上返回 ETag，因此客户端要求一个合法且匹配的响应标签；标签缺失、非法或不匹配都返回 `503`，不会复用旧正文。

异常响应只清除本次请求对应的快照；如果另一请求已经写入更新的版本，不删除它。如果缓存已清除，下次请求不带旧标签，直接请求完整正文。

## 动手练习

在 `flagship-project/course-manager-web/starter` 的 CatalogClient 完成标签校验，启用 CatalogRevalidationTest。使用 JDK 21，从仓库根目录运行：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am -Dtest=CatalogRevalidationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

测试用本机 HTTP 服务和信号闩卡住 A 的响应，先让 B 提交 v2，再释放 A 的 v1 响应。A 返回 v1 的正文，后续请求仍以 v2 的标签重新验证，无需靠睡眠猜测线程顺序。

## 常见错误与排查

不要把忽略 `W/` 写成忽略整个标签。也不要在收到迟到的 `304` 时把旧快照重新放回全局缓存。本练习是项目内部的单一目录协议，不实现通用 HTTP 代理缓存。

## 面试与复习题

为什么核对响应标签仍然不能替代请求级快照？为什么错误响应不应删除并发请求成功下载的新版本？

## 本章总结

复用正文需要三条证据：本次请求实际发送的标签、对应的已验证正文，以及远端对该标签的确认。

## 下一步

在[网关验证公开目录的条件请求](./gateway-conditional-get.md)，确认验证头不会被入口丢弃。
