# 主项目实战：目录服务容器化与健康探针

[拆分复盘](./service-review.md)已经验证了停服和恢复。现在先交付只读目录：它不需要挂载 H2 数据文件，能独立验证镜像、网络和启动状态。Web 和网关仍可运行在宿主机上。

## 第一步：不依赖 Docker 的检查

使用 JDK 21，在仓库根目录执行：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am clean verify
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
```

另开终端逐条检查：

```bash
curl -i http://127.0.0.1:18081/actuator/health/liveness
curl -i http://127.0.0.1:18081/actuator/health/readiness
curl -i http://127.0.0.1:18081/catalog/courses/JAVA-CORE
curl -i http://127.0.0.1:18081/actuator/env
```

前两个端点应返回 200 和 UP。存活表示进程是否需要重启，就绪表示能否接收流量。它们不检查每条业务数据，因此单独确认 JAVA-CORE 有三节课。环境端点应返回 404。完成后停止本机 JAR，释放 18081 端口。

## 第二步：验证镜像

准备 Linux 容器模式的 Docker、Bash、Git、curl 和 jq。使用上一步打包的 JAR：

```bash
bash flagship-project/catalog-service/verify-image.sh solution
```

脚本用当前提交标识镜像，检查版本标签、运行用户 10001、JAR 权限 0444、两类探针及课程响应，再移除本次创建的容器和镜像标签。运行时根文件系统只读，临时文件写到有大小限制的 /tmp。构建上下文通过 .dockerignore 排除源码和测试报告，只保留构建文件和可执行 JAR。

手工观察日志时可单独运行：

```bash
docker build --build-arg VCS_REF="$(git rev-parse HEAD)" -t course-catalog:local flagship-project/catalog-service/solution
docker run --rm --name course-catalog-local --read-only --tmpfs /tmp:rw,nosuid,nodev,size=64m --cap-drop ALL --security-opt no-new-privileges -p 127.0.0.1:18081:8080 course-catalog:local
```

另开终端执行 `docker logs --tail 30 course-catalog-local`，重复第一步的四条请求。镜像用环境变量把监听地址改为容器内的 0.0.0.0:8080，宿主机只发布到 127.0.0.1:18081。EXPOSE 只声明容器端口，不会替你发布端口。用 `docker stop course-catalog-local` 结束。

## 练习与验收

1. 完成[目录 starter](./catalog-service.md) 的课程查询。编辑 starter 的 application.properties，启用健康探针，保持只暴露 health 且不显示内部细节。
2. 解除 `CatalogHealthTest` 的 `@Disabled`，验证两类探针和未公开的环境、配置端点。
3. 在 starter 的 Dockerfile 中补齐镜像来源与 VCS_REF 版本标签，并为复制的 JAR 设置只读权限 0444，保留非 root 用户。

```bash
mvn -B -pl flagship-project/catalog-service/starter -am clean verify
bash flagship-project/catalog-service/verify-image.sh starter
```

只有实际运行第二条命令才能验证镜像。思考：若 JAR 直接运行正常，但宿主机访问容器超时，应如何分别核对进程监听地址、容器端口与宿主机端口映射？
