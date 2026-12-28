# 主项目实战：登录与个人进度

同一门课，Alice 完成第一节后，Bob 应该仍是 0%。本节在[分页工作台](./course-pagination.md)上接入 Spring Security 会话，课程目录继续公开，个人进度由服务器确认身份后读写。

## 启动双账号模式

在仓库根目录用 Bash 启动后端。按提示输入两个不同的非空练习密码，不要使用真实账号密码。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
read -rs -p 'alice: ' COURSE_ALICE_PASSWORD
echo
read -rs -p 'bob: ' COURSE_BOB_PASSWORD
echo
export COURSE_ALICE_PASSWORD COURSE_BOB_PASSWORD
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar --course.login.enabled=true
```

另开终端，按 [Vue 课程工作台](./course-manager-ui.md) 的步骤启动前端。练习后停止服务，执行 `unset COURSE_ALICE_PASSWORD COURSE_BOB_PASSWORD`。仅在本机运行，不要把密码写入前端、仓库或命令行参数。

不加开关时仍为单人模式，使用原表 `completed_lesson`。双账号使用新表 `learner_completion`，不把历史进度自动分给任何账号。切回单人模式可以继续原来的进度。

## 跟踪一次请求

1. 工作台请求 `GET /api/session`，读取开关、用户名和 CSRF 令牌。浏览器管理会话 Cookie。
2. 用表单提交 `POST /api/login`，字段为 `username` 与 `password`。登录、退出、修改进度时在 `X-CSRF-TOKEN` 请求头带上当前令牌。登录成功返回 204，再读会话获取新令牌。
3. Spring Security 向控制器提供 `Principal`。进度查询、写入、取消都使用这个身份。数据库以账号、课程编号、课节编号为联合主键，重复完成同一节只算一次。
4. `POST /api/logout` 使会话失效。工作台卸载旧课程组件，重新读取匿名会话。错误密码或匿名读取个人进度返回 401，缺失或过期的写入令牌返回 403。

## 练习与验收

- 后端 starter：补齐 `CourseService`，把当前身份传入仓库，保留课节归属校验。完成后解除 `LearnerSessionTest` 等练习测试的禁用标记。
- 前端 starter：补齐 `session`、`login`、`logout` 和带令牌的进度写入，启用对应契约测试。在前端目录运行 `npm test` 和 `npm run build`。
- 用 alice 登录，在 Java 基础中完成一节，刷新仍为 50%。退出后换 bob，应为 0%。让 bob 完成再取消同一节，重新登录 alice，应仍是 50%。

本节只使用两个内存账号演示会话与数据隔离，不包含注册、找回密码或生产部署。

下一步：[跨域会话与预检](./course-cors.md)。
