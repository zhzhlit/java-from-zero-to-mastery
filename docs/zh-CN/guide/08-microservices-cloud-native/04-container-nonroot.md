---
title: 容器镜像与非 root 运行
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-04"
---

# 容器镜像与非 root 运行

## 目标与入口

- 将已有 exec JAR 放入固定来源的 Java 21 运行镜像。
- 验证非 root 身份、端口边界与受限文件系统，不只检查 Dockerfile 文本。
- 让正常停止信号送达 JVM，并清理自己创建的测试资源。

先完成[可执行 JAR 与外部化配置](./03-executable-jar-config.md)。本章扩展 service-health-basics，不添加运行时或测试库依赖，使用已有 Docker CLI、JUnit、Jackson 和 Awaitility。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/starter)：补全 Dockerfile 的非 root 用户及文件权限，启用对应测试。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/solution)：完整镜像定义、构建上下文白名单及 3 项真实容器测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics#readme)：完整构建、运行、停止和清理命令。

```bash
mvn -B -pl exercises/service-health-basics/solution -am clean verify -Pcontainer-it
```

需要可用的 Linux Docker 引擎与基础镜像访问权限。启用 profile 后缺失引擎应报错，不自动退化为仅检查文件。普通 verify 仍不依赖 Docker；模块共 23 项测试，其中 3 项只有此 profile 启用才执行。starter 五个测试类分别禁用。

## 镜像来源与构建上下文

本例使用官方 Eclipse Temurin Java 21 JRE 并固定多架构 manifest 摘要。摘要记录内容身份，但不会自动吸收安全修复；基础镜像和应用依赖仍需后续更新、扫描和重测。当前本地验证平台为 Linux ARM64，不把 manifest 支持列表冒充多平台运行结果。

先构建单个 exec JAR，再以 solution 目录作为上下文。白名单 .dockerignore 不发送源代码、测试输出或凭证；若 target 中有多个旧版本，应先 clean，不能任取一个 JAR 继续部署。

```dockerfile
WORKDIR /app
COPY --chown=10001:10001 --chmod=0444 target/*-exec.jar /app/application.jar
USER 10001:10001
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8080
EXPOSE 8080
STOPSIGNAL SIGTERM
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
```

这只是完整 Dockerfile 的运行部分；FROM 的固定摘要见仓库文件，不省略来源校验。USER 指定身份，ENTRYPOINT 的数组形式避免在 JVM 前面增加 shell；不能只凭指令文本声称生效，所以测试还执行 id -u 并读取 PID 1 的命令名。

## 容器地址与宿主地址分开看

容器内需要监听 0.0.0.0 才能接收发布端口转发的流量；本例通过环境变量覆盖前章回环绑定。宿主端则显式发布到 127.0.0.1，不因此向外网开放。EXPOSE 8080 不等于已经发布 8080。

测试使用随机本机端口，并通过 docker inspect 的 JSON 读取映射，之后请求真实 readiness 和课程接口。容器 running 只表示主进程状态；本例没有镜像内 HEALTHCHECK，也不能把它当成应用已经就绪。

## 运行约束不是镜像默认属性

完整运行命令在模块 README 中，包括只读根文件系统、/tmp 的 64 MiB tmpfs、内存/CPU/PID 上限、capabilities 丢弃与 no-new-privileges。这些由启动参数决定，不会因镜像使用非 root 自动附带。

测试既检查实际 Docker 配置，也尝试写临时目录和应用目录：前者可写，后者失败。遇到权限错误应先核对真实 UID、文件权限和挂载，而不是移除所有限制或改回 root。限制资源和非 root 运行仍不等于完整隔离、授权或生产加固。

## 信号与资源清理

第三个用例让容器正常接收 SIGTERM，检查已停止、非 OOM、正常退出范围以及优雅关闭完成日志。Java 处理终止信号后可能得到 143，不把退出码单独当作成功或失败的全部证据；等待窗口太短时，强制终止也不能冒充优雅关闭。

测试仅清理唯一命名的自身容器和镜像标签，不删除用户资源，不 prune，不切换 context。基础镜像与构建缓存可以保留。失败时保存临时命令输出便于定位；不要通过忽略构建错误、换用未知镜像或跳过用例隐藏失败。

## 复习与下一步

1. 固定摘要与自动获取安全修复有什么区别？
2. 为什么容器内监听所有接口，宿主仍可仅限本机访问？
3. USER、只读根文件系统和资源限制分别由哪里控制？
4. 为什么非 root 容器仍需要可写临时目录？
5. 为什么不能只看 running 或退出码判断应用状态？

指令和镜像来源参考 [Dockerfile 文档](https://docs.docker.com/reference/dockerfile/)与 [Temurin 官方镜像](https://hub.docker.com/_/eclipse-temurin)。本章没有自动推送镜像、生产编排或秘密管理。下一步按[学习路线](../../roadmap/index.md)进入 Compose 与外部 PostgreSQL。
