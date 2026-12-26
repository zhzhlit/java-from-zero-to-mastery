# 只读课程目录服务

[第 97 课](../../docs/zh-CN/projects/catalog-service.md)将公开课程详情从 Web 应用拆出。独立进程只监听本机 18081，不读写学习记录。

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
