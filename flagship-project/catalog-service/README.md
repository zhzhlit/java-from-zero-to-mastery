# 只读课程目录服务

[第 97 课](../../docs/zh-CN/projects/catalog-service.md)将公开课程详情从 Web 应用拆出。独立进程只监听本机 18081，不读写学习记录。

[第 101 课：目录服务容器化与健康探针](../../docs/zh-CN/projects/catalog-image.md)提供探针和镜像练习。构建后执行 `bash flagship-project/catalog-service/verify-image.sh solution` 验证镜像，需要 Docker、curl 和 jq。

[第 149 课：课程详情的条件 GET](../../docs/zh-CN/projects/catalog-conditional-get.md)在公开目录路由加入 ETag，通过实际 HTTP 请求验证 `200`、`304` 和 `404`。

[第 150 课：目录客户端重新验证](../../docs/zh-CN/projects/catalog-revalidation.md)在 Web 服务复用目录正文，保留故障时的既有行为。

[第 151 课：目录条件请求的响应契约](../../docs/zh-CN/projects/catalog-validator-contract.md)验证 `304` 标签异常和并发返回时的正文匹配。

[第 154 课：预生成目录响应快照](../../docs/zh-CN/projects/catalog-response-snapshots.md)在启动时一次性生成静态目录 JSON 和标签，保留条件请求的对外行为。

[第 155 课：启动时加载外部目录快照](../../docs/zh-CN/projects/catalog-external-snapshot.md)使用 `--course.catalog.snapshot-file=本地文件路径` 替换内置目录。文件缺失或无效会阻止启动。

[第 157 课：离线预检目录快照](../../docs/zh-CN/projects/catalog-offline-check.md)使用 `--check-catalog-snapshot <file.json>` 运行同一套启动校验，但不监听端口。

[第 158 课：目录换版兼容审查](../../docs/zh-CN/projects/catalog-upgrade-check.md)使用 `--check-catalog-upgrade <baseline.json> <candidate.json>` 拒绝移除仍属于旧目录的课程和课节标识。

从仓库根目录构建并运行：

```bash
mvn -B -pl flagship-project/catalog-service/solution,flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
```

另开终端启动 Web 应用：

```bash
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar --course.catalog.port=18081
```

比较两个入口的响应：

```bash
curl -fsS http://127.0.0.1:18081/catalog/courses/JAVA-CORE
curl -fsS http://127.0.0.1:8080/api/courses/java-core
```

练习依次补全本模块 starter 的 `CatalogController.detail` 和 Web starter 的 `CatalogClient.find`。测试分别见 `CatalogApiTest` 和 `CatalogClientTest`，完成后移除对应的 `@Disabled`。
