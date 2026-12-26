# 主项目实战：课程详情缓存击穿保护

一门热门课程的缓存刚好过期，两个请求同时到达。即使[详情缓存](./course-detail-cache.md)会在 60 秒后过期、写入也能成功，两个请求仍可能先后读到空值，各自查询 H2。要减少这次重复查询，需要共享正在进行的工作。

## 从一次重叠请求看结果

1. 请求 A 把 ` java-core ` 规范化为 `JAVA-CORE`，用 `putIfAbsent` 登记一个未完成的 `CompletableFuture`。先登记再读 Redis，不在 Map 的计算回调中执行网络或数据库操作。
2. 请求 B 查询 `JAVA-CORE`，发现已有任务，等待同一结果。此时查询其他课程仍能完成。
3. A 未命中时从 H2 加载并尝试回填，随后发布详情。Redis 读取失败时仍按原规则直接查库，不再尝试回填。
4. 若课程不存在，A 以异常结束任务。B 要从 `CompletionException` 中取出原异常，否则原有 404 映射可能失效。无论成功失败，A 都在 `finally` 中按键和值移除自己的任务。

这张表只保留进行中的请求。下一次独立查询仍读 Redis，不把失败永久缓存。禁用 Redis 时保持原来的直查路径；个人进度不加入共享任务。

## 练习与验收

在 `flagship-project/course-manager-web/starter` 中实现 `CourseDetailCache.find`，保留原来的命中、回填和故障回退行为。移除 `CourseDetailCacheTest` 的 `@Disabled` 后从仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-manager-web/starter -Dtest=CourseDetailCacheTest test
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=CourseDetailCacheTest test
```

测试用锁存器暂停第一次加载，用模拟客户端统计调用次数，无需启动 Redis。成功时，两次重叠请求合计一次 GET、一次查库、一次 SETEX。课程不存在时，两次都应收到相同类型的异常且不回填；下一次请求可以重新加载。

## 复盘

- 为什么不能把个人完成率放进按课程编号共享的结果？
- 两个应用实例同时遇到过期数据时，最多能有几个加载者？
- 首个请求卡在数据库时，等待者会怎样？

保护范围是单个应用实例内的同一课程。两个实例仍可能各查一次库。等待者依赖首个请求结束；这里没有增加等待超时，也没有限制大量不同编号同时查库。
