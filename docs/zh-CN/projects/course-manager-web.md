# 主项目实战：Spring Boot 课程管理

[命令行课程管理](./flagship-roadmap.md) 已经有课程、课节和学习完成度。本章用一个 Spring Boot 单体暴露相同的核心业务，将进度存进本地 H2。课程编号和课节 ID 与 CLI 一致，但不会导入或改写现有的 `properties` 文件。

本章对应 [v0.9.0 单人版源码](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e2975b9e98dc8c51c76a7e3f3833bb53eb228a11)，以下练习以这个版本为准。当前主分支还支持 [Vue 工作台](./course-manager-ui.md)和[可选登录](./learner-sessions.md)。复现本章时请使用独立目录。

## 运行并观察

需要 Java 21。以下命令从仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar
```

另开终端，通过 HTTP 查询和更新进度：

```bash
curl -fsS http://127.0.0.1:8080/api/courses
curl -fsS http://127.0.0.1:8080/api/courses/JAVA-BASICS
curl -i -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' \
  http://127.0.0.1:8080/api/courses/JAVA-BASICS/lessons/basics-variables/progress
curl -fsS http://127.0.0.1:8080/api/courses/JAVA-BASICS/progress
```

新数据库中完成第一节后，最后一条命令返回：

```json
{"courseCode":"JAVA-BASICS","totalLessons":2,"completedLessonIds":["basics-variables"],"completionPercent":50}
```

重复同一个 PUT 仍返回 204，进度不会重复计算。在同一启动目录停止并重启服务后重新查询，记录仍在；将 `completed` 改为 `false` 可以取消。服务只监听本机；端口冲突时追加 `--server.port=18080`，并替换请求端口。

## 分层与约束

| 层 | 职责 |
| --- | --- |
| Controller / Advice | 读取路径和 JSON；拒绝缺失、空或被强制转换的布尔值；统一返回 400/404 错误体 |
| Service | 规范化课程和课节编号、检查归属、计算整数完成百分比 |
| Repository | 使用参数化 JDBC SQL 读写；按课节顺序返回课程和进度 |
| H2 | 用课程与课节的复合键阻止重复进度及跨课程记录；只持久化已完成的课节 |

`schema.sql` 创建表，`data.sql` 用示例课程初始化目录，不重建数据表，也不写学习进度。进度保存在启动目录的 `.course-manager/solution.mv.db`；同一个数据库文件只给一个实例使用。学习版采用 H2 的 `MERGE`，没有声称兼容其他数据库。这里的单一学习者是 CLI 模型的延续，不是多用户服务；不提供登录、远程访问或前端。

## 编写 starter

打开 [starter/solution 和运行说明](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/e2975b9e98dc8c51c76a7e3f3833bb53eb228a11/flagship-project/course-manager-web)。starter 已实现 HTTP、数据结构和 JDBC。补全 `CourseService`：课程编号转大写、课节 ID 转小写；课节必须属于指定课程，进度按当前课程总课节数计算。移除 starter 测试上的 `@Disabled` 后运行：

```bash
mvn -B -pl flagship-project/course-manager-web/starter -am verify
```

服务层测试检查编号规范化与跨课程写入，HTTP 测试使用独立内存数据库和随机端口，检查 204、重复写入、取消完成、400 与 404。启动文件数据库复验属于独立检查。下一步构建 [Vue 课程工作台](./course-manager-ui.md)。
