# CI 分层验证与构建门禁

## 本章目标

承接 [熔断与半开恢复](./14-circuit-breaker-recovery.md)，让项目的验证任务既能独立反馈，又能给出一个不会误放行的总结果。本章修改实际 .github/workflows/ci.yml，并增加 [ci-quality-gates](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci/gates) 的 Node 22 starter/solution 练习，不新增 Java 模块。

原先 Java、容器和文档串在一个 job 中，前面的容器步骤失败会使后面的文档步骤无法执行。分层不是删掉慢测试，而是让 Java 与文档独立运行，容器与镜像交付保留独立职责，最后汇总所有必需结果。

## 从串行步骤到依赖图

```text
verify-java -> verify-containers -> verify-delivery
verify-docs
       四项结果 -> verify
```

Java job 执行默认 `mvn -B clean verify`。文档 job 独立检查门禁契约、课程与仓库 README 链接，构建文档站，并对 Vue 工作台执行请求测试、类型检查和生产构建。

容器 job 依赖 Java，使用 Redis 服务验证中间件练习和主项目的统计消息重投。主项目测试需传入 `-Dstats.redis.port=6379`，否则默认构建会跳过真实 Redis 用例。容器 job 还验证非 root 容器、Compose/Flyway、Prometheus 及中间件运行示例。交付 job 依赖容器 job，校验并运行同一提交 SHA 的归档镜像。

每个 job 有自己的 runner 和工作目录，不能假定前一个 job 的 target 目录会自动出现。容器层按需要通过 Maven 构建相应模块；跨 runner 的镜像通过显式上传/下载 artifact 传递，交付层仍核对摘要、镜像 ID 和 revision，不通过重建镜像掩盖交付错误。

参考 [GitHub Actions job 与 needs](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-jobs)。

## always() 不代表成功

默认依赖行为会使失败 job 的后续依赖被跳过。统一 verify 使用 always()，使它在依赖未全部成功时也有机会执行判断；这不是“忽略错误”，更不能配合 exit 0 直接变绿。

门禁通过 NEEDS_JSON 接收 toJSON(needs)，由 solution 的 requireSuccessfulJobs 严格核对四个 job：

| 结果 | 门禁行为 |
| --- | --- |
| 四项全部 success | 退出 0 |
| 任意 failure / cancelled / skipped | 退出 1 |
| 缺失 job、未知状态、无效 JSON | 退出 1 |

输入通过环境变量传给固定脚本，不把 needs 拼进可执行 shell 或 JavaScript 源码。脚本不打印完整 payload。被取消的远端运行可能不会执行完门禁，这也不能被解释为验证成功。

参考 [GitHub 表达式与状态函数](https://docs.github.com/en/actions/reference/workflows-and-actions/expressions)。

## 用测试约束配置

```bash
npm ci --prefix website
npm run test:ci --prefix website
npm run check:ci --prefix website
```

solution 的 10 项测试覆盖四个必需结果、失败/取消/跳过、缺失项和 CLI 退出码；starter 相同的 10 项测试默认 test.skip，补全严格判定后移除 skip。

本章原有 18 项契约测试解析实际 YAML，不以字符串替换冒充结构检查；下一章扩展后共有 25 项契约/管道测试。固定 yaml 2.8.3，使用 YAML 1.2 并拒绝重复键；核对 Java 21、Node 22、只读权限、依赖图、四个显式集成 profile、SHA artifact 与统一门禁。测试主动注入缺失依赖、忽略失败、条件跳过、交付重建、exit 0 等错误，确认它们被拒绝。

这是白名单式的项目契约，未来有意修改工作流时应同步调整并审查契约；它不是 GitHub 调度器模拟器，也不能证明远端容器或 artifact 服务实际可用。Maven 默认 verify 也不会运行这些 Node 测试，需要单独执行对应命令。

## 门禁、分支保护与发布

统一检查名称仍为 verify，交付检查仍为 verify-delivery，避免无意更改已有检查标识。本阶段没有自动设置仓库分支保护、管理员绕过规则或 Pages 发布依赖；建议维护者将统一门禁设为必需检查，但不能仅凭有这个 job 就宣称 main 已受保护。

现有触发器仍是 main push 和 pull_request。普通功能分支推送不会自动触发这个 CI；推送成功、PR 创建、CI 运行、main 合并和网站发布是不同状态。

文档失败时，容器层可能仍产生供诊断的镜像归档，但总门禁必须失败；artifact 存在不是全体验证成功。反过来，容器失败不再阻止独立文档层给出结果，也不能被当成“可忽略的成功”。

复习：为什么总门禁需要 always() 又必须检查结果？为什么 skipped 不能默认为 success？为什么跨 job 需要 artifact，而不是直接引用上一个 runner 的文件？为什么本地静态检查不能证明远端 CI 通过？

下一步学习 [CI 失败证据与诊断](./16-ci-failure-evidence.md)。
