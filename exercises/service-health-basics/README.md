# 服务运行与容器基础练习

使用项目既有 Spring Boot 3.3 基线，新增由 Boot BOM 管理的 spring-boot-starter-actuator。通过框架可用性事件和健康分组暴露探针，不手写健康聚合器或 HTTP 状态映射。

## 任务与验证

starter 已提供应用、只读课程入口、配置属性和探针配置；依次完成就绪状态、优雅停机、exec JAR 和非 root 镜像。23 项测试在五个测试类上分别 `@Disabled`，完成后移除对应标记。solution 默认运行普通测试 14 项及 JAR 集成测试 6 项；另外 3 项真实容器测试由 container-it profile 显式启用。

```bash
mvn -B -pl exercises/service-health-basics/starter -am test
mvn -B -pl exercises/service-health-basics/solution -am verify
mvn -B -pl exercises/service-health-basics/solution -am package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency
java -cp 'exercises/service-health-basics/solution/target/classes:exercises/service-health-basics/solution/target/dependency/*' io.github.javamastery.exercises.servicehealth.ServiceHealthApplication --server.port=18080
```

Windows 将 classpath 分隔符改为 `;` 并使用适合当前终端的引号。服务仅绑定 127.0.0.1；18080 被占用时选择其他空闲端口。停止服务使用启动终端的 Ctrl+C。

另一终端查询：

```bash
curl -i http://127.0.0.1:18080/actuator/health/liveness
curl -i http://127.0.0.1:18080/actuator/health/readiness
curl -i http://127.0.0.1:18080/api/courses
```

## 状态与边界

| 内部状态 | 对应探针 HTTP | 含义 |
| --- | --- | --- |
| LivenessState.CORRECT | liveness：200 / UP | 应用内部存活状态正常 |
| LivenessState.BROKEN | liveness：503 / DOWN | 内部存活状态异常 |
| ReadinessState.ACCEPTING_TRAFFIC | readiness：200 / UP | 应用报告可接收流量 |
| ReadinessState.REFUSING_TRAFFIC | readiness：503 / OUT_OF_SERVICE | 应用报告暂不接收流量 |

TrafficReadiness 通过 AvailabilityChangeEvent 发布就绪状态，不直接修改健康 JSON，也不改变 liveness。它是应用内部协作者，没有公开的 HTTP 状态切换接口；测试才直接发布 BROKEN 存活事件。

探针报告不是请求过滤器。即使 readiness 报 503，直接访问本例 `/api/courses` 仍可能得到 200；真正摘流需要调用方或编排平台遵守探针结果。本例没有负载均衡器，不承诺切换状态后现有连接立即断开或在途请求被取消。两个分组独立，readiness UP 也不能替代 liveness 检查。

## 暴露与测试

配置显式启用 probes，两个分组分别只包含 livenessState、readinessState，与业务共用服务器端口。HTTP 仅暴露 health，不显示 components/details；不开放 env、beans、heapdump、metrics、configprops 或 shutdown。根 `/actuator/health` 是聚合入口，不应直接当作存活或就绪分组的同义词。

6 项测试启动真实嵌入式服务器并使用随机端口，覆盖启动状态、拒绝流量时的存活/业务请求、重复切换与恢复、独立分组、隐藏详情和未暴露端点。每项测试结束后恢复内部可用性状态，不靠 sleep 等待状态变化，也不通过删除测试或改写固定 JSON 掩盖框架行为。

本例没有引入 Spring Security；本地绑定和最小暴露不等于生产鉴权方案。部署前需要网络访问控制、安全评审及合适的探针超时/阈值。不把数据库、缓存等共享外部依赖直接加入 liveness，避免把外部故障误判为本应用需要反复重启；是否加入 readiness 需结合降级及依赖范围评估。

探针部分不提供 Kubernetes 部署、真实外部依赖检查、自动重启或生产 SLA。就绪信号与真正关闭的区别见下方优雅停机练习。

- [Spring Boot 3.3 探针与健康分组](https://docs.spring.io/spring-boot/3.3/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes)

## 优雅停机与在途请求

solution 使用既有 Spring Boot/Tomcat 机制，不添加关闭引擎：

```yaml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 5s
```

starter 保留上一章配置；先添加这两项，再启用 GracefulShutdownTest。普通启动方式与前面相同，Ctrl+C 通常通过正常 JVM 关闭流程退出；部署工具应向已确认的进程发送正常终止信号，不使用强制杀死模拟优雅停机。

4 项测试用随机端口启动真实 Tomcat，控制请求已进入处理器后才关闭上下文：空闲关闭、等待在途请求完成、关闭期间新连接不能完成业务访问、等待窗口耗尽。测试通过 latch 协调，使用已有 starter-test 中的 Awaitility 有界观察网络状态，不靠固定 sleep。

`/test/inflight` 和控制 gate 只存在于测试源码，在应用扫描包之外，由测试显式注册，不进入发布 JAR。普通服务没有公开的慢请求或关闭开关。正常关闭发布 REFUSING_TRAFFIC 后，服务器逐步停止接收新请求；Tomcat 可以在网络层拒绝连接或使客户端超时，不保证新请求收到 HTTP 503。持久连接及其他 Web 服务器行为需单独验证。

正常用例明确放行请求并确认 HTTP 200 后关闭结束。超时用例将等待预算设为 1 秒，保留 gate，不把容器终止请求当作业务完成；进入处理器前后累计的演示计数不会自动回滚。测试结束始终释放 gate 并关闭自身 HTTP 客户端、执行器和上下文，不留下阻塞线程。超时场景可能出现连接已关闭的容器告警，测试仍验证真实状态而不是隐藏错误。

timeout-per-shutdown-phase 是每个生命周期阶段的等待预算，不是进程必须在 5 秒内退出的保证。客户端、后台任务、数据库事务、其他阶段及部署平台也可能有自己的时限；本章不提供这些资源的统一停止协议、请求重试去重或跨实例摘流传播保证。

- [Spring Boot 3.3 优雅停机](https://docs.spring.io/spring-boot/3.3/reference/web/graceful-shutdown.html)

## 可执行 JAR 与外部化配置

solution 的 spring-boot-maven-plugin 使用仓库既有 Boot 版本，repackage 将可执行包附加为 exec classifier，保留原普通 JAR。普通 JAR 仍可供 Maven/classpath 使用；运行独立服务应选择 -exec.jar，不混淆两个产物。

```bash
mvn -B -pl exercises/service-health-basics/solution -am clean verify
java -jar exercises/service-health-basics/solution/target/service-health-basics-solution-0.8.5-SNAPSHOT-exec.jar --server.port=18080 --learning.title="Java service"
```

不再需要手动拼接运行时依赖；仍需 Java 21。服务维持回环地址绑定、健康端点最小暴露和前章优雅停机配置。打包不等于完成生产加固或漏洞修复。

CourseDisplayProperties 使用已有 @ConfigurationPropertiesScan 模式绑定 learning.title。默认值在包内 application.yml 中；null、空白或超过 200 字符的标题使启动失败，不静默回退。GET /api/courses 返回绑定后的标题。标题仅是非敏感教学配置，不用来演示密码或令牌。

Unix 环境变量示例（Windows 使用终端自己的环境变量语法）：

```bash
LEARNING_TITLE="From environment" java -jar exercises/service-health-basics/solution/target/service-health-basics-solution-0.8.5-SNAPSHOT-exec.jar --server.port=18080
```

外部 application.properties 可放在启动工作目录中，内容例如 learning.title=From file。只使用自己控制的配置目录，注意工作目录会影响文件发现；不要把不可信上传文件当作应用配置。对本章验证的来源，命令行高于环境变量，环境变量高于外部文件，外部文件高于包内默认值。这不是整个 Spring 配置优先级表。

starter 已配置 Failsafe，但没有配置 Boot repackage；按 solution 中的目标形态添加插件、exec classifier 和主类，再启用对应属性测试与 JarLaunchIT。不要用跳过测试或添加外部 classpath 让“可执行包”测试通过。

JarLaunchIT 在 package 之后由 Failsafe 执行；mvn test 只验证普通测试，不会生成并启动可执行包，必须运行 verify。6 项集成测试检查双 JAR 结构、默认启动、外部文件、环境变量、命令行优先级和无效配置失败。实际用 ProcessBuilder 执行 java -jar，每次使用独立工作目录、随机端口和独立日志。

测试临时通过 Boot 自带 WebServerPortFileWriter 监听器获取端口，端口文件放在 JUnit 临时目录，不解析启动日志，不改变正式应用默认行为。测试只修改子进程的配置环境，最终关闭自己启动的 JVM 与 HTTP 客户端；若必须强制清理子进程，测试会失败而非把它当作优雅退出。测试源码和 JUnit 依赖不会打入可执行包。

默认配置不是秘密管理方案。不要把敏感值放在可被进程列表或 shell 历史查看的命令行中，也不要为了排查覆盖顺序而公开 env/configprops 端点。本章不引入远程配置中心、容器、生产发布或跨平台信号保证。

- [Boot 可执行打包与 classifier](https://docs.spring.io/spring-boot/3.3/maven-plugin/packaging.html)
- [Boot 外部化配置](https://docs.spring.io/spring-boot/3.3/reference/features/external-config.html)

## 容器镜像与非 root 运行

先完成前面的 exec JAR 打包，再构建 solution 目录中的 Dockerfile：

```bash
mvn -B -pl exercises/service-health-basics/solution -am clean verify
docker build --tag java-mastery-service:local exercises/service-health-basics/solution
docker run --detach --name java-mastery-service-local --read-only --tmpfs /tmp:rw,nosuid,nodev,size=64m --cap-drop ALL --security-opt no-new-privileges --memory 512m --cpus 1 --pids-limit 128 --publish 127.0.0.1:18080:8080 --env LEARNING_TITLE="Container course" java-mastery-service:local
docker logs java-mastery-service-local
curl -i http://127.0.0.1:18080/actuator/health/readiness
docker exec java-mastery-service-local id -u
```

选择未占用的端口和未使用的容器名字，不覆盖已有资源；服务启动需要时间，以探针为准，不用固定 sleep 假定就绪。启动失败时先查看自己容器的日志。

```bash
docker stop --time 10 java-mastery-service-local
docker logs java-mastery-service-local
docker rm java-mastery-service-local
```

Dockerfile 固定官方 Java 21 JRE 的多架构摘要，复制构建后的单个 exec JAR，以 10001:10001 运行，使用 exec 形式的 ENTRYPOINT 让 Java 成为 PID 1。摘要固定便于复核，不代表自动获取安全修复或完成漏洞扫描；更新摘要后应重新验证。仅本阶段的本地 Linux ARM64 运行经过实测，不据此宣称所有架构均已运行验证。

容器内用 SERVER_ADDRESS=0.0.0.0 覆盖原回环绑定，才能经发布端口访问；宿主映射仍明确限制为 127.0.0.1。EXPOSE 只是端口说明，不会自动向宿主公开端口。不要为了连通而无意改成公网绑定。

.dockerignore 采用白名单，只发送 Dockerfile、忽略规则和 target 下的 exec JAR；不发送源码、Maven 缓存、测试日志或仓库凭证。COPY 的通配符要求只有一个匹配产物；多个旧 JAR 应先 clean，而不是随机选择一个。镜像中不包含测试端点或测试依赖。

镜像的非 root 用户是默认运行身份；只读根文件系统、临时目录、内存/CPU/PID 限制、丢弃 capabilities 和 no-new-privileges 是运行参数，不是仅写 Dockerfile 就自动具有的性质。本例给 /tmp 提供 64 MiB tmpfs，让 Tomcat/JVM 有临时写入空间；不要把应用目录整体挂载为可写来掩盖权限错误。

starter 的 Dockerfile 仍缺少非 root USER 和复制权限限制，是待完成练习，不能当作生产镜像使用。补全后启用 ContainerImageIT，运行真实容器验证：

```bash
mvn -B -pl exercises/service-health-basics/solution -am clean verify -Pcontainer-it
```

普通 verify 不要求 Docker，容器用例明确标为未启用；启用 profile 后，引擎不可达、镜像构建或运行失败都会使构建失败，不静默跳过。CI 单独执行这个 profile，不能用普通测试通过代替容器验证。

3 项用例覆盖实际 UID/Java PID 1 与 HTTP 配置、只读根文件系统和受限运行参数、SIGTERM 与关闭日志。测试随机映射本机端口，使用唯一镜像标签和容器名；只删除自己创建的容器/标签，不 prune，也不重置 Docker context。基础镜像和构建缓存可以保留。失败时保留测试临时输出供定位。

Docker stop 的等待窗口应留出关闭余量；Java 正常处理 SIGTERM 后退出码可能为 143，不能只看非零就断言未执行关闭。本例同时检查关闭日志及非 OOM 状态，不把强制删除当作正常停机证据。没有内置 HEALTHCHECK，容器处于 running 也不代表应用已就绪；测试通过真实 HTTP 探针观察。

这些措施不是完整安全沙箱或生产部署方案。本章不使用 privileged、宿主目录挂载、公开 Docker socket 或自动发布镜像。下一步再组合 Compose 与外部 PostgreSQL。

- [Dockerfile 指令](https://docs.docker.com/reference/dockerfile/)
- [Eclipse Temurin 官方镜像](https://hub.docker.com/_/eclipse-temurin)
