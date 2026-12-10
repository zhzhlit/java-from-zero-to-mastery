---
title: 可执行 JAR 与外部化配置
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-04"
---

# 可执行 JAR 与外部化配置

## 目标与入口

- 区分普通 JAR、可执行包和实际部署。
- 用同一个打包产物验证外部文件、环境变量与命令行覆盖。
- 在 package 之后启动真实产物，不把类路径测试冒充发布包验证。

先完成[优雅停机与在途请求](./02-graceful-shutdown.md)，并复习 [Spring Boot 配置](../05-enterprise-development/02-spring-boot-configuration.md)。本章继续扩展 service-health-basics，使用既有 Boot 版本和配置属性模式，不增加运行时第三方依赖。

- [starter](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/starter)：添加 exec classifier 的 repackage 配置，逐章启用测试。
- [solution](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics/solution)：完整双产物打包、标题绑定、4 项属性测试和 6 项发布包测试。
- [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics#readme)：完整命令、测试阶段与配置边界。

```bash
mvn -B -pl exercises/service-health-basics/starter -am verify
mvn -B -pl exercises/service-health-basics/solution -am clean verify
```

模块共 20 项测试：14 项普通测试，6 项在 package 后运行的集成测试；starter 四个测试类分别禁用。

## 保留普通包，附加可运行包

Boot Maven 插件的 repackage 为应用打包启动器及运行时依赖。本例使用 exec classifier，不替换原普通 JAR，避免后续 Maven/classpath 调用方误把 BOOT-INF 内的类当作普通根目录类使用。

```xml
<configuration>
    <classifier>exec</classifier>
    <mainClass>io.github.javamastery.exercises.servicehealth.ServiceHealthApplication</mainClass>
</configuration>
```

还需在插件 execution 中绑定 repackage。插件版本来自项目 spring.boot.version，不照抄参考文档的最新版本升级全仓库。构建后普通 .jar 与 -exec.jar 同时存在；只有后者是本章独立启动的目标。

```bash
java -jar exercises/service-health-basics/solution/target/service-health-basics-solution-0.8.10-SNAPSHOT-exec.jar --server.port=18080 --learning.title="Java service"
```

完整打包机制见 [Boot 打包文档](https://docs.spring.io/spring-boot/3.3/maven-plugin/packaging.html)。生成可运行包不代表已经配置生产网络、鉴权、资源限制或依赖安全更新。

## 同一个产物，不同配置来源

CourseDisplayProperties 绑定 learning.title，Controller 不再硬编码课程标题。包内默认值仍为“服务健康检查”，通过已有扫描机制注册。标题必须非空白且最多 200 字符；无效值使启动失败，避免错误部署悄悄使用默认内容。

本章验证的相对顺序是：

```text
命令行 --learning.title
  > 环境变量 LEARNING_TITLE
  > 工作目录 application.properties
  > 包内 application.yml
```

例如在自己控制的启动目录中放置 learning.title=From file；环境变量可覆盖它，命令行还可进一步覆盖环境变量。文件来源与工作目录有关；外部配置并非任意远程文件的自动信任机制。其他来源、profile 与更完整顺序需参考 [Boot 外部化配置](https://docs.spring.io/spring-boot/3.3/reference/features/external-config.html)，不能只用这四项推出所有覆盖结果。

不要使用密码或令牌演示命令行覆盖。命令行可能进入进程列表及终端历史，env/configprops 也不应为了调试而公开。本例继续仅开放最小 health HTTP 端点。

## 验证必须经过 package

普通测试在 Surefire 阶段验证值对象、探针和停机。JarLaunchIT 由 Failsafe 的 integration-test/verify 目标运行，处于 JAR 打包之后，所以能检查发布包本身。

6 项打包测试分别覆盖双产物结构、包内默认值、外部文件、环境变量、命令行覆盖以及无效配置启动失败。每个启动用例实际执行 java -jar，在临时目录中生成自有文件，使用随机端口访问真实 HTTP。

测试通过 Boot 内置端口文件监听器读取实际端口，而不是解析启动日志。正常启动后检查就绪端点与课程标题，默认包还验证测试端点不可访问、env 不暴露。清理只处理本次创建的子 JVM；需要强制清理时测试失败，不用它掩盖退出问题。

因此 mvn test 通过只能证明普通测试，不能代替 mvn verify。也不能用 IDE 启动或 java -cp 成功替代可执行产物验证。报告分别位于 target/surefire-reports 与 target/failsafe-reports。

## 复习与下一步

1. 为什么保留普通 JAR，而不是让所有调用方依赖可执行包？
2. 同时设置环境变量与命令行标题，应该观察到哪个值？
3. 为什么启动工作目录会影响外部文件发现？
4. 为什么无效配置应失败，而不是默默回退默认值？
5. mvn test 与验证真实发布包之间还差哪些步骤？

本章不包含远程配置中心、秘密管理或生产发布。下一步进入[容器镜像与非 root 运行](./04-container-nonroot.md)，继续按[学习路线](../../roadmap/index.md)推进。
