# 微服务与云原生综合复盘练习

用 Node 22 在本机回环地址运行 CI 门禁、候选探测、切流后的课程查询和回滚验证。沿用 CI 门禁与蓝绿路由器的 solution，不改真实 GitHub Actions 发布流程。

在 starter 实现 `reviewRelease({ needs, router, candidate, entryPort })`。任务是串联现有能力，不重新实现 CI 规则或候选探针：

1. 使用门禁判断能否开始发布，只保留白名单中的 CI 状态。
2. 必须已有旧版可供回滚，且两个版本标记不同、入口不能直指后端端口。候选探针失败时，保持当前流量，不执行回滚。
3. 经过稳定入口请求 `/api/courses`，确认 HTTP 200 且包含预期课程标记。请求须有时间上限；失败时尝试回滚。
4. 切回后再次查稳定入口。只有实际返回旧版标记，结果才是 `rolled-back`；否则分别记录回滚被拒绝或恢复未验证。每个未执行的步骤都标为 `not-run`。

移除 starter 测试中的 `test.skip` 后练习。运行参考实现：

```bash
node --test exercises/cloud/review/solution/*.test.mjs
```

课程与发布诊断表见 [中文课程](../../../docs/zh-CN/guide/08-microservices-cloud-native/20-cloud-native-review.md)。
