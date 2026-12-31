# 课程网关

[第 99 课：网关路由与统一入口](../../docs/zh-CN/projects/course-gateway.md)。使用 JDK 21，网关仅监听本机。仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution -am verify
```

分别在三个终端运行：

```bash
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar --course.catalog.port=18081
java -cp flagship-project/course-gateway/solution/target/classes io.github.javamastery.flagship.gateway.CourseGateway
```

用 `curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE` 验证 Web 路由，改用 `/api/catalog/courses/JAVA-CORE` 验证公开目录路由。修改端口时，在 Java 的 `-cp` 前添加 `-Dgateway.port=18080 -Dweb.port=8080 -Dcatalog.port=18081` 并替换对应值。

starter 需实现 `Route` 和 `CourseGateway.endpoint`，移除 `GatewayTest` 的 `@Disabled` 后运行 `mvn -B -pl flagship-project/course-gateway/starter -am test`。

[第 152 课：网关转发公开目录条件请求](../../docs/zh-CN/projects/gateway-conditional-get.md)验证公开目录的请求标签和响应标签能经过网关，会话路由保持原状。

[三服务 Compose 编排](../../docs/zh-CN/projects/course-compose.md)通过 `-Dweb.host=web -Dcatalog.host=catalog` 设置上游主机，镜像内 `-Dgateway.address=0.0.0.0` 接受容器网络请求，普通本机运行仍使用回环地址。
