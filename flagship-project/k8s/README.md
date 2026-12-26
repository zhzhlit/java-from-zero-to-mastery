# 本地 Kubernetes 练习

[第 104 课](../../docs/zh-CN/projects/kind-review.md)提供部署后验收。完成部署后用 Node.js 22 执行 `bash flagship-project/k8s/verify-kind.sh`。脚本仅在通过 HTTP 检查后写入 `target/review.json`。GitHub Actions 中的 Verify course cluster 使用独立临时集群。

[第 103 课](../../docs/zh-CN/projects/course-kubernetes.md)部署目录、Web 与网关。仅用于全新、专用的 kind 练习集群。准备 JDK 21、Maven、Git、Docker、kind、kubectl、Bash 和 OpenSSL。

在仓库根目录执行：

```bash
mvn -B -pl flagship-project/catalog-service/solution,flagship-project/course-manager-web/solution,flagship-project/course-gateway/solution -am clean verify
kind create cluster --name course-lab
bash flagship-project/k8s/deploy-kind.sh solution
kubectl --context kind-course-lab -n course-lab port-forward service/gateway 18080:18080
```

脚本会创建新命名空间，已存在时停止，避免覆盖已有 Secret 和数据。镜像只加载到本地集群，不推送到仓库。另开终端请求 `curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE`。练习结束后停止端口转发。仅在确认集群为本次练习专用且数据不再需要时，执行 `kind delete cluster --name course-lab`，这会删除该集群的全部资源与进度。

`workloads/` 为共享工作负载，`starter/config.yaml` 是待修正的配置，`solution/config.yaml` 是参考答案。两种模式使用相同的 Java solution 镜像。离线检查见 `node --test website/scripts/k8s.test.mjs`，需先安装 website 依赖。
