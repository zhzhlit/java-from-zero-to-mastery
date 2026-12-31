# 主项目实战：拆出只读课程目录服务

从[缓存击穿保护](./cache-singleflight.md)继续。我们先选择一个无需共享事务的边界：公开课程详情。浏览器仍然请求 Web 应用，只有 Web 知道目录服务的地址。

## 哪些数据跨进程

| 请求 | 默认模式 | 设置 `course.catalog.port=18081` |
| --- | --- | --- |
| 查询课程详情 | 本地详情缓存与 H2 | Web 通过 HTTP 读取目录快照 |
| 列表、搜索、分页 | 本地 H2 与 Lucene | 不变 |
| 查询和更新进度 | Web 校验学习者与课节归属 | 不变 |

目录只接收规范化课程编号，不接收 Cookie、密码、学习者编号或完成状态。响应包含 `code`、`title`、`level` 和按显示顺序排列的 `lessons`。双方各自声明数据类型，不依赖对方的 Java 类。

## 启动与观察

使用 JDK 21，从仓库根目录构建两个 solution。第一个终端运行：

```bash
mvn -B -pl flagship-project/catalog-service/solution,flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
```

第二个终端启动 Web：

```bash
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar --course.catalog.port=18081
```

第三个终端执行：

```bash
curl -i http://127.0.0.1:18081/catalog/courses/JAVA-CORE
curl -i http://127.0.0.1:8080/api/courses/java-core
curl -i http://127.0.0.1:8080/api/courses/missing
```

前两个请求均返回 200，内容一致。第三个返回 404。现在只停止第一个终端的目录服务，再运行：

```bash
curl -i http://127.0.0.1:8080/api/courses/java-core
curl -i http://127.0.0.1:8080/api/courses/java-core/progress
```

默认单人模式下，详情返回 503，进度仍返回 200。连接超时设为 500 毫秒，读取超时设为 2 秒。目录不可用不能误报为课程不存在。去掉端口参数或设为 0 并重启 Web，即可恢复本地详情路径。

## 动手练习

1. 在 `flagship-project/catalog-service/starter` 中完成 `CatalogController.detail`：去除首尾空白，按固定语言环境转大写，未知编号返回 404。
2. 在 `flagship-project/course-manager-web/starter` 中完成 `CatalogClient.find`。只传课程编号；保留 404，将网络失败、服务端错误和编号不符的响应映射为 503。
3. 分别移除两个测试类的 `@Disabled`，确认服务端 2 项、客户端测试均执行。客户端测试使用本机临时 HTTP 服务，不要求手动启动目录进程。

本课[原始版本](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/5da81c81a6958d04498b9294a933f55b22d1d88d)有 5 项客户端测试。当前版本还需完成[目录调用超时、重试与降级](./catalog-resilience.md)的练习。

```bash
mvn -B -pl flagship-project/catalog-service/starter -Dtest=CatalogApiTest test
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=CatalogClientTest test
```

## 边界与复盘

目录可以独立启动、更新和停机，代价是多一次网络调用。它使用与演示课程一致的静态快照，没有同步 H2 的变更，因此不适用于自定义课程或压测数据。写入进度始终按本地课节校验，不依据远程快照授权。

如果快照滞后，为什么本地回退可能显示另一份课程？哪些错误值得重试？先区分 404、超时与 5xx，再决定是否降级。

进阶：[课程详情的条件 GET](./catalog-conditional-get.md)演示如何让只读目录服务在内容未变化时省去重复响应体。
