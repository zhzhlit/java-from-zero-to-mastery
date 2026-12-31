---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：预生成目录响应快照

## 学习目标

把只读静态目录的 JSON 和 ETag 一次性算好，省去每次请求的序列化和标签计算，同时保持条件 GET 的响应契约。

## 前置知识

完成[课程详情的条件 GET](./catalog-conditional-get.md)和[目录响应正文的传输基线](./catalog-transfer-baseline.md)。

## 真实问题场景

原来的浅层过滤器能让命中的 `304` 不发送正文，但仍需要生成正文来计算标签。目录中的两门演示课程启动后不变，可以直接复用启动时生成的表示。

## 原理与设计思想

启动时用现有 Jackson 配置序列化课程详情，再从同一份字节计算 ETag 并成对保存。请求阶段只按规范化课程编号查找快照：不存在仍返回 `404`；存在时交给 [Spring MVC 的条件请求处理](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-caching.html#webmvc-caching-etag-lastmodified)，匹配标签返回无正文的 `304`，否则发送保存的 JSON。

同样的字节产生同样的标签。若渲染配置改变了字节，即使 JSON 语义一致，标签也可以更新，客户端会重新获取正文。首次升级后旧的浅层标签不会继续命中。

## 动手练习

在 `flagship-project/catalog-service/starter` 的 CatalogController 完成启动时快照准备，启用 CatalogSnapshotTest。使用 JDK 21，从仓库根目录运行：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am verify
```

测试分别检查启动时的序列化次数、重复查找时不再调用序列化器、相同表示跨实例标签一致，以及实际 HTTP 的 `200`、`304` 和 `404`。

## 最佳实践及边界

快照只适用于小而稳定的公开目录。它增加启动工作和常驻内存；若数据在运行中可编辑，必须设计快照更新和失效机制。这里验证的是请求路径不再调用序列化器，不宣称已量化 CPU 或延迟收益。

## 面试与复习题

为什么不能把某个启动时间直接当作 ETag？如果正文可动态编辑，如何同时替换正文与标签，避免客户端读到错配版本？

## 本章总结

将静态表示生成移出请求路径，并从实际响应字节派生标签；这样可以分别验证对外契约和内部工作量。

## 下一步

[启动时加载外部目录快照](./catalog-external-snapshot.md)，把演示数据的交付从应用构建中拆出来。
