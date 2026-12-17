# 主项目实战：Redis Streams 统计消费

如果统计已写入 H2，进程却在确认消息前退出，下一次消费会不会多算一分钟？本节用同一个统计任务比较两种执行方式。默认直接扫描 H2；打开消息模式后，H2 仍负责保存任务和结果，Redis Streams 只传递任务版本与失败次数。

## 启动与观察

使用独立的本机 Redis 7 实例，不共用课程缓存或其他项目的数据库。另开一个终端按[课程管理服务](./course-manager-web.md)启动 solution，在启动命令末尾添加 `--course.stats.stream-port=16390`。

```bash
redis-server --bind 127.0.0.1 --protected-mode yes --port 16390 --save '' --appendonly no
```

按[异步学习统计](./progress-stats.md)提交一次进度。待统计就绪后执行：

```bash
redis-cli -p 16390 XINFO GROUPS course:stats:v1
redis-cli -p 16390 XPENDING course:stats:v1 statistics
```

确认消费组为 `statistics`，正常处理后 pending 数量为 0。已确认消息还会执行 XDEL，因此空流不等于没有消费过。若 Redis 停机，调度器会记录异常，进度仍写入 H2。恢复实例后，调度器会重新建组并补发等待中的任务。

## 为什么消息可以重投

每轮先读固定消费者 `local` 自己的 pending，再读组内未投递的消息。两者都为空时才从 H2 选择最多 50 个等待任务发布。一次只处理一个批次。

| 中断位置 | 下次执行 |
| --- | --- |
| 发布前 | H2 仍为 PENDING，可以再发布 |
| 读消息后，数据库尚未记录结果 | 未确认消息优先重读 |
| 统计或失败次数已写入，尚未 XACK | 旧版本、旧次数或非 PENDING 不再匹配，只确认消息 |
| XACK 之后、XDEL 之前 | 可能残留已确认条目，不会因残留再次消费 |

业务处理失败且已记录失败次数时，确认的是**本次尝试**。下一轮会带上新的次数；第三次失败进入 FAILED，按[失败统计任务重试](./stats-retry.md)恢复。若记录失败次数的 SQL 也失败，异常会阻止确认。消息字段损坏时记录消息 ID 并清除坏消息，原始任务仍由 H2 保存。

## 练习与验证

在 Web starter 实现 `StatsStream.run` 和 `ProgressStats.consume`。读任务、写成功结果、记录失败都要校验版本、次数和状态。启用 `ProgressStatsTest`，先验证重复投递不多扣重试次数，再用专用 Redis 验证确认前中断。以下命令运行参考实现：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -Dtest=ProgressStatsTest -Dstats.redis.port=16390 test
```

未指定 `stats.redis.port` 时只跳过真实 Redis 用例。测试使用随机流名，结束时删除该流。这里固定单进程、单消费组，不能让多个应用共用同一条流；没有实现多实例接管或跨库事务。

下一步：[课程搜索压测基线](./catalog-baseline.md)。
