# 蓝绿发布与回滚演练

[归档交付](./07-image-delivery.md) 验证了同一个制品可以被接手运行。本章关注运行后的切流：先在独立端口启动候选，再决定入口是否切过去。沿用 [蓝绿发布练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/deploy) 的 starter/solution，需要 Java 21、Maven 和 Node 22，不需要 Docker。

## 三个动作不能互相代替

| 动作 | 本章的判断依据 |
| --- | --- |
| 候选验证 | readiness 返回 HTTP 200 和 `UP`，课程查询返回预期标记；两次 HTTP 检查共用一个 2 秒预算 |
| 切流 | 检查通过后更新当前目标；稳定入口的下一次请求访问新实例，原来的在途请求不会被重发 |
| 回滚 | 保留旧实例，重新验证通过后才切回；失败则保持当前目标并报告原因 |

只看到进程存活或端口打开不足以切流。readiness 与业务冒烟都通过也只是一次检查，不保证之后始终健康。活动实例随后出错时，本例返回 502，不把失败隐藏在自动重试或自动回滚里。

## 用同一份 JAR 启动两个实例

先在仓库根目录构建：

```bash
mvn -B -pl :service-health-basics-solution -am verify
```

两个终端都从仓库根目录运行。示例端口如有占用请整体替换，别停止其他应用。终端一启动在用的蓝实例：

```bash
java -jar exercises/cloud/health/solution/target/service-health-basics-solution-0.8.15-SNAPSHOT-exec.jar \
  --server.port=18081 --learning.title=blue
```

终端二启动绿实例，先故意给它错误的业务标记：

```bash
java -jar exercises/cloud/health/solution/target/service-health-basics-solution-0.8.15-SNAPSHOT-exec.jar \
  --server.port=18082 --learning.title=wrong-build
```

终端三启动稳定入口。管理命令只从该终端的标准输入读取，不通过 HTTP 暴露：

```bash
node exercises/cloud/deploy/solution/rehearse.mjs 18080 18081 18082
```

在另一个终端查看候选 readiness 和稳定入口：

```bash
curl -fsS http://127.0.0.1:18082/actuator/health/readiness
curl -i http://127.0.0.1:18080/api/courses
```

等两个实例的 readiness 均为 `UP` 后，按表在路由器终端输入命令；每步都重新请求稳定入口：

| 操作 | 稳定入口的预期结果 |
| --- | --- |
| 未输入命令 | HTTP 503，没有活动实例 |
| 输入 `blue` | HTTP 200，课程标题 `blue` |
| 输入 `green`（此时绿为 `wrong-build`） | 路由器拒绝切换，仍返回 `blue` |
| 只停止自己的绿进程，以 `--learning.title=green` 重启；待 readiness 为 `UP` 后再次输入 `green` | 返回 `green`；`status` 中保留 `blue` |
| 输入 `rollback` | 重新检查旧实例后返回 `blue` |

完成后在路由器终端输入 `quit`，再用 Ctrl+C 停止自己启动的两个 JVM。

## 这个练习不承诺什么

课程标题只用于区分两个演练实例，不是生产制品身份。真实发布应记录不可变制品标识、发布审计、监控和回滚条件；同一份修订的应用也可能需要面对不同的数据库状态。单进程的内存状态不会跨重启保留，本练习不提供负载均衡器高可用、TLS、数据库迁移或生产访问控制。把入口切回旧进程也不会倒转已执行的写入或数据库变更。

动手练习：保留绿实例服务，停止蓝实例后再尝试回滚。观察回滚被拒绝时，为什么绿实例仍继续处理请求。

下一步按 [学习路线](../../roadmap/index.md)练习数据库变更与应用回滚的兼容边界。
