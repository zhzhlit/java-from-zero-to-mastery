# 贯穿式主项目

本目录用于承载“在线学习与知识社区”主项目的业务实现。项目会随课程阶段逐步演进，从命令行课程管理开始，逐步扩展到 Spring Boot、前后端分离、缓存、搜索、消息队列、微服务、云原生和 AI 学习助手。

完整路线见：[在线学习与知识社区主项目路线](../docs/zh-CN/projects/flagship-roadmap.md)。

## v0.12.2 本地 Kubernetes 部署

[本地集群运行说明](k8s/README.md)包含三服务清单、ConfigMap 练习、Secret 注入和进度卷。

## v0.12.1 三服务 Compose 编排

[课程与验收步骤](../docs/zh-CN/projects/course-compose.md)使用 [Compose 配置](compose.yml) 启动目录、Web 和网关。在仓库根目录执行：

```bash
mvn -B -pl flagship-project/catalog-service/solution,flagship-project/course-manager-web/solution,flagship-project/course-gateway/solution -am clean verify
docker compose -f flagship-project/compose.yml up -d --build
```

网关入口为 http://127.0.0.1:18080，普通 `docker compose -f flagship-project/compose.yml down` 保留进度卷。单独执行 `bash flagship-project/verify-compose.sh` 使用临时项目验证容器重建与故障恢复。

## v0.11.3 微服务拆分复盘

[自动演练](service-review/README.md)使用真实进程比较接口，验证目录停服期间的进度写入及恢复。

## v0.11.2 课程网关

[课程网关](course-gateway/README.md)提供统一入口，按路径选择目录或 Web，工作台可通过 `COURSE_API_PORT=18080` 接入。

## v0.11.0 只读课程目录

[目录服务](catalog-service/README.md)独立运行，Web 可按需通过 HTTP 读取公开详情，个人进度仍由 Web 管理。

## v0.9.1 Vue 课程工作台

启动下方 Spring Boot solution 后，按 [前端运行说明](course-manager-ui/README.md) 启动工作台，查看课程、切换课节完成状态并复验持久化。

## v0.9.0 Spring Boot 课程管理

[`course-manager-web`](course-manager-web/README.md) 提供课程列表、课节详情和学习进度 API，用 H2 本地文件保留数据。starter 和 solution 各有独立入口，CLI 和旧学习记录不变。

## v0.4.0 验证入口

v0.4.0 不扩展主项目业务功能，重点是把命令行课程管理作为工程化验证样例。学习者应能够运行模块级测试、全仓验证、文档链接检查和文档构建，并理解这些命令与 CI 的关系。

推荐验证命令：

```bash
mvn -B -pl flagship-project/course-manager-cli -am test
mvn -B verify
npm run check:links --prefix website
npm run docs:build --prefix website
```

## v0.3.11 范围

v0.3.11 提供第一步可运行实现：

```text
flagship-project/course-manager-cli
```

它使用 Java 21、Maven 和 JUnit 5 实现命令行课程管理的最小业务闭环：

- 示例课程与课时建模。
- 课程编号查询、标签查询和阶段分组。
- 学习进度记录和完成百分比。
- 本地 `properties` 文件保存与读取。
- 命令行入口与自动化测试。

从仓库根目录验证：

```bash
mvn -B -pl flagship-project/course-manager-cli -am test
java -cp flagship-project/course-manager-cli/target/classes io.github.javamastery.flagship.cli.CourseManagerApp
```

命令行阶段不提供：

- 数据库脚本
- 前端页面
- Docker 或 Kubernetes 部署文件

前后端入口见上方。部署和其他后续实现仍按路线图逐阶段补充。
