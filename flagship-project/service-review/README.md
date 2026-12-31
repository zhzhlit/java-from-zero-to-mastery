# 微服务拆分复盘

[第 100 课](../../docs/zh-CN/projects/service-review.md)对比单体与拆分后的公开详情，验证目录停服期间的进度写入与恢复结果。

从仓库根目录执行，确保 PATH 使用 JDK 21 和 Node.js 22：

```bash
mvn -B -pl flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution,flagship-project/course-gateway/solution -am clean verify
node --test flagship-project/service-review/solution/review.test.mjs
```

`scenario.mjs` 启动本机 Java 子进程，使用动态端口和独立的 H2 内存库。无需手工启动网关、Web、目录或 Redis。服务退出、请求超时或断言失败都会使演练失败。

在 `starter/review.mjs` 完成 `reviewSplit`，将 `starter/review.test.mjs` 的 `test.skip` 改为 `test`，再执行：

```bash
node --test flagship-project/service-review/starter/review.test.mjs
```

不要修改场景驱动或用固定响应替代实际请求。

## 公开目录条件请求

第 152 课在原有停服恢复流程之前增加[公开目录条件请求验收](../../docs/zh-CN/projects/gateway-conditional-get.md)，复用同一组服务进程。

第 153 课增加[目录响应正文的传输基线](../../docs/zh-CN/projects/catalog-transfer-baseline.md)。构建上述模块后，用 `node flagship-project/service-review/solution/measure-catalog-transfer.mjs` 输出 JSON 对比报告。

第 156 课增加[目录换版与回退联调](../../docs/zh-CN/projects/catalog-snapshot-rollover.md)。执行同一联调命令，验证仅重启目录进程时的标签变化、Web 正文和进度。

第 159 课增加[目录发布前门禁演练](../../docs/zh-CN/projects/catalog-release-gate.md)。联调用实际 JAR 拒绝不兼容文件，先确认原服务没有被停止，再换入兼容文件并回退。
