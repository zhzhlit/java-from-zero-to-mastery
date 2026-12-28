# 主项目实战：集群部署验收与证据

[部署清单](./course-kubernetes.md)通过检查，不代表集群已能接收请求。本课把构建、加载镜像、检查就绪、访问网关和保存结果串起来。先判断每项证据能证明什么，再决定部署是否成功。

## 从构建到访问

在 GitHub Actions 中打开 **Verify course cluster**。推送主项目或对应工作流改动会触发独立任务。任务使用 JDK 21 构建三个 solution，在临时 kind 集群加载镜像，应用 ConfigMap、Secret 和工作负载。脚本等待三个 Deployment 就绪、进度卷 Bound，再通过临时本机端口转发访问网关。

本机复验需要先按上一课完成部署。使用 Node.js 22，在仓库根目录执行：

```bash
bash flagship-project/k8s/verify-kind.sh
kubectl --context kind-course-lab -n course-lab get pods,services,pvc
kubectl --context kind-course-lab -n course-lab logs deployment/catalog --tail=20
```

脚本自行开启并关闭端口转发，不会删除本地集群。不要把日志、会话响应或 Secret 内容作为公开产物。

## 检查四条路径

| 网关路径 | 验收条件 |
| --- | --- |
| /api/catalog/courses/JAVA-CORE | 200，课程编号正确，有三节课 |
| /api/courses/JAVA-CORE | 200，完整 JSON 与公开目录一致，不能有本地降级标记 |
| /api/session | 200，登录已开启；不保存响应中的 CSRF 令牌 |
| /api/courses/JAVA-CORE/progress | 匿名请求获得 401，不能把 403 或 5xx 当作通过 |

只有脚本本次成功退出时，才使用 `flagship-project/k8s/target/review.json`。文件包含执行检查时的 Git 提交、时间和上述公开结果。CI 产物名称包含提交与运行次数，保留七天。手工复验时，当前工作树的提交不一定等于已部署版本；不要把旧文件当成本次成功记录。

## 练习

在 `flagship-project/k8s/starter/review.mjs` 实现 `review(get)`，参数是接收路径并返回 Response 的函数。按表检查响应并仅返回测试约定的字段，移除同目录测试的 skip：

```bash
node --test flagship-project/k8s/starter/review.test.mjs
node --test flagship-project/k8s/solution/review.test.mjs
```

这些测试使用模拟响应，不需要集群。尝试让 Web 使用本地降级数据，即使内容碰巧与目录相同，为什么仍不能证明 Web 到目录的网络链路正常？如果访问失败，先区分镜像加载、Pod 就绪、存储绑定和 HTTP 断言分别在哪一步失败。
