# 主项目实战：本地 Kubernetes 部署与配置

沿用[三服务 Compose](./course-compose.md)的镜像构建上下文，把服务名、端口、密码和存储分别交给 Kubernetes 管理。先验证集群内部访问，再用端口转发连接本机，不要求安装 Ingress 控制器。

## 从请求找到 Pod

客户端通过本机 18080 访问 gateway。网关根据路径访问 web:8080 或 catalog:18081。Service 的 selector 必须匹配 Deployment 的 Pod 标签，targetPort 指向容器中名为 http 的端口。三个 Service 都是 ClusterIP。

| 工作负载 | 配置与就绪条件 |
| --- | --- |
| catalog | ConfigMap 把镜像默认端口 8080 改成 18081。就绪与存活分别使用 Actuator 的 readiness 和 liveness。 |
| web | ConfigMap 指向 catalog，开启登录。两个练习密码分别引用 learners Secret 的 alice 和 bob。就绪检查查询本地课程列表。 |
| gateway | JAVA_TOOL_OPTIONS 提供 Web 和目录服务名。就绪检查经 Web 读取课程列表。 |

目录故障不应触发 Web 重启，所以不要把远程详情请求当作 Web 存活检查。Web 采用单副本和 Recreate，进度卷挂载在 /data。集群需要能动态创建 ReadWriteOnce 卷的默认 StorageClass。不要把 H2 当成可跨副本共享的数据库。

## 无集群练习

先在仓库根目录执行：

```bash
npm ci --prefix website
node --test website/scripts/k8s.test.mjs
```

检查 `flagship-project/k8s/starter/config.yaml`。修正目录监听端口、Web 的目录地址和网关上游地址，移除 `website/scripts/k8s.test.mjs` 中 starter 用例的 skip，再次运行。配置值必须是字符串；不要把密码写进 ConfigMap。测试只检查 YAML 关联关系，不代表 API Server 已接受对象或 Pod 已就绪。

## 本地集群验收

按[运行说明](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/flagship-project/k8s)创建专用 kind 集群。部署脚本将三个本地镜像加载进节点，生成两个独立的随机练习密码并通过标准输入创建 Secret，不打印密码。Secret 引用限制了应用配置的分发范围，但不等于集群已启用静态加密。

保持网关端口转发，另开终端执行：

```bash
curl -i http://127.0.0.1:18080/api/catalog/courses/JAVA-CORE
curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE
curl -i http://127.0.0.1:18080/api/courses/JAVA-CORE/progress
kubectl --context kind-course-lab -n course-lab get pods,services,pvc
kubectl --context kind-course-lab -n course-lab logs deployment/web --tail=30
```

两条详情请求应返回 200 且内容一致，匿名请求个人进度应返回 401。若 Pod 为 Pending，检查卷是否 Bound；若出现 ErrImageNeverPull，核对节点中加载的镜像名与标签。若网关没有就绪端点，先排查 Web，再检查 Service 选择器。

通过环境变量注入的配置不会随 ConfigMap 更新而自动变化。修改配置后，应用配置并重启对应 Deployment，观察 rollout status。Web 重启会丢失内存会话，重新登录与进度持久化是两件事。
