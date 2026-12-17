# Java 从入门到精通

一套面向大学生、Java 初级开发者和中级开发者的开源学习项目，以 Java 21 为基线，提供系统课程、工程手册和递进式实战。

> 当前学习版本：v0.10.1。课程已覆盖 Java 基础、企业开发、中间件、Java 高级及云原生综合复盘；主项目提供 Spring Boot 课程管理 API 和 Vue 学习工作台。

## 三条学习主线

- **系统课程**：按照明确路线从开发环境、Java 基础逐步走向企业开发、JVM、分布式和云原生。
- **精选手册**：面向日常开发快速查阅 API、实践边界和排查方法。
- **实战项目**：使用独立小项目训练单项能力，并通过“在线学习与知识社区”持续演进综合工程能力。

## 技术基线

- Java 21 LTS
- Maven 3.9+
- JUnit 5
- Spring Boot 3
- VitePress 1.6
- GitHub Actions 与 GitHub Pages

## 快速开始

验证全部 Java 示例和练习（课程版本表示学习进度，Maven 的 SNAPSHOT 版本用于标识构建产物，两者独立）：

```bash
mvn -B verify
```

运行第一个示例：

```bash
mvn -B -pl examples/first-java-program -am clean test
java -cp examples/first-java-program/target/classes io.github.javamastery.examples.HelloJava
```

更多命令见[分阶段验证](exercises/README.md#分阶段验证命令)。练习时先完成 starter，再对照 solution。

验证主项目命令行课程管理：

```bash
mvn -B -pl flagship-project/course-manager-cli -am test
java -cp flagship-project/course-manager-cli/target/classes io.github.javamastery.flagship.cli.CourseManagerApp
```

运行 [Spring Boot 课程管理主项目](flagship-project/course-manager-web/README.md)：

```bash
mvn -B -pl flagship-project/course-manager-web -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

启动文档站：

```bash
npm install --prefix website
npm run docs:dev --prefix website
```

构建并检查文档及仓库 README 链接：

```bash
npm run check:links --prefix website
npm run test:ci --prefix website
npm run check:ci --prefix website
npm run docs:build --prefix website
```

验证 Vue 工作台（Node.js 22.12 及以上的 22.x 版本）：

```bash
npm ci --prefix flagship-project/course-manager-ui
npm test --prefix flagship-project/course-manager-ui
npm run build --prefix flagship-project/course-manager-ui
```

本地默认使用根路径。GitHub Pages 部署时自动读取站点路径。模拟项目子路径构建可运行
`PAGES_BASE_PATH=/java-from-zero-to-mastery npm run docs:build --prefix website`。
构建后会检查首页的 CSS、JavaScript 和学习路线是否指向实际生成的文件。

## 从这里开始

- [学习路线](docs/zh-CN/roadmap/index.md)
- [第一个 Java 程序](docs/zh-CN/guide/01-getting-started/01-first-java-program.md)
- [开发环境与 IntelliJ IDEA](docs/zh-CN/guide/01-getting-started/02-development-environment-and-idea.md)
- [练习索引](exercises/README.md)
- [命令行课程管理主项目](flagship-project/README.md)
- [Spring Boot 课程管理实战](docs/zh-CN/projects/course-manager-web.md)
- [Vue 课程工作台实战](docs/zh-CN/projects/course-manager-ui.md)
- [课程分页查询](docs/zh-CN/projects/course-pagination.md)
- [登录与个人进度](docs/zh-CN/projects/learner-sessions.md)
- [跨域会话与预检](docs/zh-CN/projects/course-cors.md)
- [Redis 课程详情缓存](docs/zh-CN/projects/course-detail-cache.md)
- [课程搜索与排序](docs/zh-CN/projects/course-search.md)
- [异步学习统计](docs/zh-CN/projects/progress-stats.md)
- [工作台统计刷新](docs/zh-CN/projects/stats-ui.md)
- [异步结课通知](docs/zh-CN/projects/completion-notices.md)
- [工作台结课通知](docs/zh-CN/projects/notices-ui.md)
- [失败统计任务重试](docs/zh-CN/projects/stats-retry.md)
- [工作台统计重试](docs/zh-CN/projects/retry-ui.md)
- [Redis Streams 统计消费](docs/zh-CN/projects/stats-stream.md)
- [课程搜索压测基线](docs/zh-CN/projects/catalog-baseline.md)
- [Lucene 索引排序与性能对比](docs/zh-CN/projects/search-sort.md)
- [主项目演进路线](docs/zh-CN/projects/flagship-roadmap.md)

<details>
<summary>工具手册与贡献指南</summary>

- [AI 规格工作流选型：Spec Kit、OpenSpec 与 Superpowers](docs/zh-CN/handbook/ai-spec-workflows.md)
- [RAG 工具与平台选型：Kapa.ai、Mastra、MimirQ 与 WeKnora](docs/zh-CN/handbook/rag-platforms.md)
- [Typora 图片上传与图床配置：PicList、Cloudflare R2 与 Markdown 迁移](docs/zh-CN/handbook/typora-image-hosting.md)
- [写作规范](docs/zh-CN/writing-guide.md)
- [贡献指南](CONTRIBUTING.md)

</details>

## 仓库结构

```text
docs/               课程、手册、路线和项目文档
examples/           可独立运行的知识点示例
exercises/          按 8 个阶段分组的练习，见 exercises/README.md
mini-projects/      阶段性小项目
flagship-project/   贯穿式主项目
website/            VitePress 文档站
```

练习目录已按阶段收拢并缩短名称，例如 `exercises/spring/transactions`、`exercises/cloud/health`。保留 starter/solution、Maven artifactId 和 Java 包名；详细分组与运行方式见[练习索引](exercises/README.md)。

## 内容状态

- `planned`：已规划，尚不可学习
- `draft`：编写中，内容可能变化
- `learning-ready`：内容完整，可用于学习
- `verified`：已在声明的技术版本上复核和验证

默认学习导航只展示 `learning-ready` 和 `verified` 内容。

## 参与贡献

欢迎提交勘误、内容建议、练习、示例和项目改进。较大的新增主题请先创建 Issue，确认范围后再实现。提交前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 许可证

- 代码及构建配置采用 [Apache License 2.0](LICENSE-CODE)。
- 原创文档和图示采用 [CC BY 4.0](LICENSE-DOCS)。
- 第三方素材遵循其各自声明的许可证。
