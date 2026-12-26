# 主项目实战：三服务 Compose 编排

上一课把[目录服务](./catalog-image.md)打成镜像。现在加入 Web 和网关。目标是只发布网关端口，重建 Web 时能重新读到学习进度，停掉目录时仍能访问进度。

## 跨容器调用

| 服务 | 容器内地址 | 配置来源 |
| --- | --- | --- |
| gateway | gateway:18080 | JVM 参数指定 web.host 和 catalog.host，默认上游端口为 8080 和 18081 |
| web | web:8080 | COURSE_CATALOG_HOST=catalog，COURSE_CATALOG_PORT=18081 |
| catalog | catalog:18081 | SERVER_PORT 覆盖镜像默认的 8080 |

容器内的 127.0.0.1 指向它自己。Compose 在默认网络中按服务名解析地址，只有网关映射到宿主机 127.0.0.1:18080。单独运行 Java 程序时仍默认监听和访问回环地址。上游主机来自启动配置，不能用请求参数指定。

网关是普通 Java JAR，使用类路径和主类启动；Web 与目录是 Spring Boot 可执行 JAR。三个镜像都使用非 root 用户。Web 把 H2 文件写入挂载到 /data 的命名卷，其他服务不挂载学习数据。不要让多个 Web 实例共用这个 H2 文件。

## 启动与观察

需要 JDK 21 和带 Compose v2 的 Docker。在仓库根目录执行：

```bash
mvn -B -pl flagship-project/catalog-service/solution,flagship-project/course-manager-web/solution,flagship-project/course-gateway/solution -am clean verify
docker compose -f flagship-project/compose.yml config --quiet
docker compose -f flagship-project/compose.yml up -d --build
docker compose -f flagship-project/compose.yml ps
docker compose -f flagship-project/compose.yml logs --tail 30 web
```

如果宿主机端口冲突，先设置 `export COURSE_GATEWAY_PORT=28080`，并替换下方 URL 端口。depends_on 只安排启动顺序，不保证课程接口已经就绪。先确认两条查询都返回 200：

```bash
curl -i http://127.0.0.1:18080/api/catalog/courses/JAVA-CORE
curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE
```

默认使用单人模式。写入一条练习进度，重建 Web，等待详情恢复后读取进度：

```bash
curl -i -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' http://127.0.0.1:18080/api/courses/JAVA-CORE/lessons/core-oop/progress
docker compose -f flagship-project/compose.yml up -d --no-deps --force-recreate web
curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE/progress
docker compose -f flagship-project/compose.yml down
```

写入应返回 204，重建后 completedLessonIds 仍包含 core-oop。普通 down 保留命名卷。自动演练使用独立项目和临时卷，检查非 root 用户、重建持久化、目录停服时的 502 和 503、进度可读及目录恢复；结束时移除演练项目的卷。需要 Bash、curl 和 jq：

```bash
bash flagship-project/verify-compose.sh
```

## 练习与复盘

在网关 starter 中完成前一课的路由练习，再实现 `CourseGateway.endpoint`。允许服务名和本机 IPv4 地址，拒绝路径、用户信息与越界端口。移除 GatewayTest 上的禁用标记。没有 Docker 时仍可运行：

```bash
mvn -B -pl flagship-project/course-gateway/starter -am test
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution -am test
```

这些测试验证地址构造和本机 HTTP 行为，不能证明 Compose DNS、端口发布或卷权限正确。为什么只重启 Java 进程不足以证明容器重建后仍有数据？如果课程能查询但写入失败，应如何检查 /data 的挂载与用户权限？
