# CI 门禁与失败取证练习

本章是 Node 22 与 GitHub Actions 配置练习，不新增 Java Maven 模块。沿用 starter/solution：starter 可载入，14 项测试默认 test.skip；solution 有 10 项门禁与 4 项证据测试。工作流另有 25 项契约/管道测试，合计 39 项实际执行、14 项练习跳过。

## 任务

补全 starter/require-success.mjs 的 requireSuccessfulJobs，只允许四个必需 job 的 result 全部严格等于 success。空输入、缺失 job、failure、cancelled、skipped、未知状态都必须失败；不能把 skipped 当成“无需验证”。

移除 starter/require-success.test.mjs 的 test.skip 后执行：

```bash
node --test exercises/ci/gates/starter/require-success.test.mjs
```

实际 CI 的统一 verify job 只运行 solution，不引用 starter：

```bash
npm ci --prefix website
npm run test:ci --prefix website
npm run check:ci --prefix website
```

solution CLI 从 NEEDS_JSON 环境变量解析 GitHub toJSON(needs)，成功退出 0，任何必需结果不成功或 JSON 无效则退出 1。错误输出不打印整份 payload。可直接验证缺失结果会失败：

```bash
NEEDS_JSON='{}' node exercises/ci/gates/solution/require-success.mjs
```

预期退出码为 1，不能因为命令确实“运行过”就认为门禁通过。CLI 的成功、失败和非法 JSON 路径也在测试中执行。

下一章补全 starter/write-evidence.mjs 的 createEvidence：只保留固定 job ID 和允许的状态，将缺失/非法状态标明，不复制 outputs 或其他原始字段。再移除 write-evidence.test.mjs 的 test.skip。实际 CI 仍只运行 solution。

## 工作流分层

| Job | 依赖 | 责任 |
| --- | --- | --- |
| verify-java | 无 | Java 21 默认 clean verify，不启动外部服务 |
| verify-docs | 无 | npm ci、门禁测试、工作流契约、链接与文档构建 |
| verify-containers | verify-java | Redis、非 root 容器、Compose/Flyway、Prometheus、middleware 冒烟及镜像归档 |
| verify-delivery | verify-containers | 下载同一 SHA 的镜像归档，校验后运行，不重新构建 |
| verify-catalog-delivery | verify-java | 下载同一 SHA 的结业 JAR，用 JDK 21 独立验收，不依赖 Docker |
| verify | 上面四项 | always() 后读取真实 needs，只有全部 success 才通过 |

文档验证不再被容器错误挡住；但整个 CI 的成功仍然要求容器和交付通过。Redis 验证选择三个原有 solution 模块及其 -am 依赖；四个显式集成 profile 均保留，没有通过删除或禁用测试实现“分层”。

门禁名称 verify 与交付名称 verify-delivery 保留。是否将它们设为必需检查属于 GitHub 仓库规则，本阶段不修改分支保护或 Pages 发布配置。

## 失败证据

Java 和容器 job 失败时只上传 Surefire/Failsafe 的 *.txt 报告；文档 job 将各验证命令通过带 pipefail 的 Bash 管道保存日志，失败后上传 target/ci-evidence/*.log。原命令失败不能因为 tee 成功而变成绿色。

verify 在判定前将 needs 精简为 target/ci-evidence/ci-results.json，判定后在未取消时上传。报告只含 schemaVersion、四个固定 job ID 与状态，不含 outputs、原始 JSON 或环境变量。报告生成不代表验证成功，严格门禁仍单独执行。

新取证 artifact 名称包含 github.sha 与 github.run_attempt，保留 3 天；重跑不会与旧取证同名。现有镜像 artifact 协议不变。测试报告缺失时 warn 不掩盖先前失败；统一结果文件缺失时 error，不能假装完整取证。

没有归档 XML 系统属性、Maven settings、.env、.git 或整个工作区。但文本报告/日志仍可能包含业务数据，这不是通用脱敏器；引入真实凭证或业务用例前须审查输出。公共仓库 artifact 也不能被视为秘密存储。取消、启动失败、磁盘或上传失败时可能没有完整证据。

## 契约与边界

website/scripts/check-ci.mjs 用固定版本 yaml 2.8.3 按 YAML 1.2 解析实际 ci.yml，拒绝重复键，核对 job 依赖、必需命令、只读权限、profile、SHA 镜像交付及严格门禁。测试会注入错误依赖、缺失 profile、continue-on-error、exit 0 等回归，确认检查确实能拒绝。

门禁本身只依赖 Node 内置模块，不需要 npm install 或 YAML 解析器。YAML 解析器只服务于文档检查层的结构验证。静态契约与 actionlint 都不等于实际远端 Actions、Redis 或 Docker 集成通过。

CI 仍仅由 main push 和 pull_request 触发。推送普通功能分支不自动产生远端 CI 结果；本机按用户要求不运行 Docker profiles，不能据此将容器结果写成 success。

课程见 [CI 分层验证与构建门禁](../../../docs/zh-CN/guide/08-microservices-cloud-native/15-layered-ci-gates.md)。

后续见 [CI 失败证据与诊断](../../../docs/zh-CN/guide/08-microservices-cloud-native/16-ci-failure-evidence.md)。
