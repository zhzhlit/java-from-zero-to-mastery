---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 主项目实战：课程详情的条件 GET

## 学习目标

用 ETag 对公开课详情做重新验证，保持原有 JSON 响应和不存在资源的语义。

## 前置知识

完成[拆出只读课程目录服务](./catalog-service.md)。本课直接访问目录服务，不改变网关、Web 缓存或学习进度逻辑。

## 真实问题场景

读取方周期性请求一门公开课的详情。即使课标题和课节完全没变，目录服务仍然重复发送同一份 JSON。读取方已有正文时，可以带上它对应的标签。

## 请求与响应

| 请求 | 预期 |
| --- | --- |
| 首次 GET 或标签不匹配 | `200`，返回当前 JSON 与 ETag |
| `If-None-Match` 匹配当前标签 | `304`，返回 ETag，不发送正文 |
| 课程不存在，即使请求携带标签 | `404`，不生成课程 ETag |

## 原理与设计思想

将 [Spring MVC 的 Shallow ETag 过滤器](https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html#filters-shallow-etag)限定在 `/catalog/courses/*`，不作用于健康检查。这个过滤器要先生成响应，再决定是否把正文发给客户端。本课减少未变化正文的传输，不宣称减少后端查询或序列化。

## 可运行代码

使用 JDK 21，在仓库根目录构建并启动 solution：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am verify
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
```

在另一个终端取出首次响应的标签，并原样带回，包括引号：

```bash
url=http://127.0.0.1:18081/catalog/courses/JAVA-CORE
etag=$(curl -fsS -D - -o /dev/null "$url" | awk 'tolower($1)=="etag:" {sub(/\r$/, "", $2); print $2}')
test -n "$etag" && curl -i -H "If-None-Match: $etag" "$url"
```

预期第二次响应为 `304 Not Modified`，没有正文。

## 动手练习

在[本课原始版本](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/6dbdacd9973b13615ac75410ceb9891c3f69ef45)完成 starter 的 CatalogHttpCache 过滤器注册，再启用 CatalogConditionalGetTest。测试使用临时端口和实际 HTTP 请求；除验证相同标签外，还要用另一门课的标签验证当前正文仍以 `200` 返回。当前源码已切换到[预生成目录响应快照](./catalog-response-snapshots.md)，仍可运行上述请求验证对外行为。

## 常见错误与排查

客户端没有可复用的正文时不要发送这个条件。出现意外的 `200` 时，核对路径、标签引号以及内容是否已经更新。不要把 `304` 当成无内容的成功结果去覆盖本地已有正文。

## 本章总结

ETag 表示客户端已有的响应版本。条件 GET 适合重复读取稳定的公开数据，但不会替代服务端缓存。

## 下一步

让 [Web 的目录客户端](./catalog-revalidation.md)保存标签和正文，并在收到 `304` 时配对复用。
