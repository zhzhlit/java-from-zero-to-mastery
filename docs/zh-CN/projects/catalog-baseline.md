# 主项目实战：课程搜索压测基线

一个返回空数组的接口可能非常快。要判断搜索是否值得优化，第一步是固定数据和查询，并确保每次拿到的都是正确的一页。

## 固定一次实验

按仓库 `flagship-project/course-manager-web/benchmark/README.md` 的命令运行。用 H2 内存库生成 5,000 门课，启动时全部建立 Lucene 索引。在本机请求以下路径：

```text
GET /api/courses/catalog/pages?q=catalog&order=ASC&page=1&size=10
```

所有课程都匹配。每次检查 HTTP 200、总数 5,000、页码和每页条数，并逐条检查编号 LOAD-00001 至 LOAD-00010、标题和级别。四个虚拟用户分别串行发送请求，不设思考时间。每人预热 250 次，正式每轮每人 20,000 次，最多运行一分钟。校验失败、请求失败或迭代数不足均不能通过。

## 基线记录

后端版本 `11ef7ea`，macOS arm64、Zulu JDK 21.0.7、256 MiB 固定堆、JVM 可用处理器数设为 4，k6 2.4.0 与服务同机。预热后保持同一 JVM，以下三轮未开启 JFR。延迟取 k6 的 `http_req_duration`，不含客户端 JSON 校验；吞吐量按每秒请求数取整。

| 轮次 | 正确响应 | P50 (µs) | P95 (µs) | P99 (µs) | 请求/秒 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1 | 80,000 | 194 | 490 | 887 | 13,023 |
| 2 | 80,000 | 132 | 264 | 472 | 19,450 |
| 3 | 80,000 | 132 | 265 | 484 | 19,546 |

三轮 HTTP 失败数均为 0。首轮明显慢于后两轮，不能仅凭数据断言是 JIT 或 GC。用各轮 P95 的中位数 265 µs 作为本机对照，它不是把 24 万条样本合并后算出的 P95。这里重复请求同一个热词，不代表真实流量分布或线上容量。

## 从样本定位热点

另开一轮采样，不把分析开销混入基线。用 `jcmd -l` 确认本次服务的 PID，启动记录后立即在另一终端重复正式请求，25 秒后查看报告。

```bash
jcmd "$PID" JFR.start name=catalog settings=profile filename=catalog.jfr duration=25s
jfr view hot-methods catalog.jfr
```

这次样本中，Lucene 的 `TopFieldCollector` 下 `countHit`、`collect` 和 `thresholdCheck` 分别占 9.76%、5.84%、5.66%；`LZ4.decompress` 占 5.57%。这是采样占比，不是单次请求各阶段的耗时占比。

回到 [CourseSearch 的查询过程](./course-search.md)：首页只需十条，但必须保持准确总数和编号顺序。下一步可让索引按同一顺序构建，验证是否减少收集工作；同时要检查降序、末页和无匹配查询。不能直接截断匹配总数来换取更低延迟。

## 练习

完成 benchmark 的 starter 响应校验，启用测试，尝试交换前两条结果并观察断言。CI 只运行确定性的校验测试，不用开发机的微秒数作为合并门槛。

下一步：[Lucene 索引排序与性能对比](./search-sort.md)。
