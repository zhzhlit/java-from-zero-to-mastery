# CI 失败证据与诊断

## 本章目标

承接 [CI 分层验证与构建门禁](./15-layered-ci-gates.md)，为失败结果留下可定位、范围明确的证据。继续使用 [ci-quality-gates](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci-quality-gates) 的 Node 22 starter/solution，不新增 Java 模块或依赖，不需要本机 Docker。

红色结果只能说明验证没通过，不能单凭状态判断是编译、测试、文档、下游环境还是交付失败。本章保留原始 job 结果，不用“成功上传日志”覆盖原来的失败。

## 分层收集

| 来源 | 收集内容 | 条件 |
| --- | --- | --- |
| Java | Surefire/Failsafe 的 *.txt 报告 | failure() |
| 容器集成 | 相同的 Maven 文本报告 | failure() |
| 文档 | 安装、门禁测试、契约、链接与构建日志 | failure() |
| 统一 verify | 四个固定 job 的精简状态 JSON | 未取消时，判定后上传 |

交付脚本原有的清理逻辑仍向 job 控制台输出容器日志，本章不额外归档整份镜像或 Docker 工作目录。新的取证 artifact 名称同时包含提交 SHA 和 run_attempt，保留 3 天；同一次运行重跑时，新证据不会与前一次取证同名。原有镜像交付 artifact 协议不变。

诊断步骤允许在失败后运行，但必需验证步骤仍不能被条件跳过或设置 continue-on-error。测试失败后的报告缺失只发出警告，job 原本的失败不变；统一结果文件缺失则视为取证失败，不能把缺文件写成成功。

## tee 不能吞掉失败

```bash
set -o pipefail
npm run check:links --prefix website 2>&1 | tee target/ci-evidence/links.log
```

每个新日志步骤显式使用 Bash 并开启 pipefail，否则前面的验证失败、后面的 tee 成功时，管道可能返回成功。测试实际运行一个输出诊断文字后退出 17 的进程，验证日志保存且管道仍退出 17；不是只检查脚本中有没有 pipefail 字样。

这些日志使用固定路径，CI 只上传 target/ci-evidence/*.log，不上传整个工作区。目录准备或验证命令启动前失败时，可能没有对应文件，需要回看 GitHub job 控制台，不能声称“所有失败都已归档”。

## 精简结果而非转储输入

solution/write-evidence.mjs 从 NEEDS_JSON 读取数据，只输出 schemaVersion 与四个固定 job 的状态。允许的状态为 success、failure、cancelled、skipped；缺失标为 missing，不合法的原始值标为 invalid，不复制原始文本或 outputs。

输入 JSON 无效时，CLI 写入固定错误说明并返回非零，不将原始输入写进报告。报告生成发生在严格判定之前，上传发生在判定之后；因此门禁失败时也有机会留下状态证据。报告存在仍不等于四项验证成功。

starter 暂时直接转存 needs，存在不受控字段泄漏的问题。补全 createEvidence 的白名单，再移除对应测试的 test.skip；实际工作流只引用 solution。

```bash
npm run test:ci --prefix website
npm run check:ci --prefix website
```

当前 39 项测试实际执行，14 项 starter 测试按学习进度跳过。新增测试检查输出字段白名单、缺失/非法状态、CLI 文件内容与退出码，并注入扩大归档范围、丢失重跑标识、隐藏管道失败和错误步骤顺序等回归。

## 证据的安全边界

不上传 XML 系统属性、环境变量快照、Maven settings、.env、.git 或整个目录。即便路径有白名单，测试异常和命令日志仍可能包含凭证、URL 或业务数据；本例没有通用日志脱敏能力，引入真实数据前必须审查输出。不要把公共仓库 artifact 当作秘密存储。

取消、runner 故障、磁盘或上传服务失败，都可能使证据不完整。GitHub 控制台、Maven 文本报告和精简 JSON 需结合判断；不能从“没有报告”推断“没有失败”。本地静态契约和模拟退出码不证明远端 artifact 上传或 Docker 集成已经执行。

参考 [GitHub job 与依赖结果](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-jobs) 和 [状态检查表达式](https://docs.github.com/en/actions/reference/workflows-and-actions/expressions)。本章不修改仓库分支保护或 Pages 发布规则。

复习：为什么失败后上传报告不能使用默认成功条件？为什么 tee 需要 pipefail？为什么状态报告不应复制 outputs？为什么重跑证据需要区别于上一次尝试？

下一步按 [学习路线](../../roadmap/index.md)进入依赖审计与升级验证。
