# 报名架构综合验收

[上一课](./15-enrollment-retry.md)用模拟存储让第一次写入失败。现在把同样的重试策略交给 MemoryStore 和 JdbcStore，检查两次并发请求的返回值和最终名单能否相互印证。

## 先预测结果

两个请求都先读完 A 班的初始名单，再各自调用条件写入。每个请求最多尝试两次。下表的返回值不分先后：

| 初始状态 | 请求 | 返回值 | 最终名单与版本 |
| --- | --- | --- | --- |
| 空班，1 席，版本 0 | alice、bob | ENROLLED、FULL | 成功者一人，版本 1 |
| 空班，1 席，版本 0 | alice、alice | ENROLLED、ALREADY_ENROLLED | 只有 alice，版本 1 |
| 空班，2 席，版本 1 | alice、bob | ENROLLED、ENROLLED | 两人都在，版本 3 |

第三行先用 replace 把容量从 1 调到 2，这一步已提交版本 1。随后两次报名各推进一次版本。只断言两次成功，可能漏掉第二次写入覆盖第一名学员的问题。

## 只同步第一轮读取

打开[架构练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/architecture)的 starter 测试接口 StoreContract：

1. 调整 [第 125 课](./14-store-contract.md) 的 afterBothReads。CyclicBarrier 会循环使用，但成功的线程已经退出，重试者若进入下一轮就会等到超时。可让屏障动作在释放两个读者前设置共享的 AtomicBoolean，后续读取直接返回新的快照。
2. 实现 raceWithRetry。两个任务共用同一个包装后的存储，各调用一次 enrollWithRetry，最大尝试次数为 2。先提交两个任务，再按提交顺序限时取得结果，最后关闭线程池。不能先等第一个任务完成再提交第二个。
3. 解除三个 retry 方法的禁用。保留原来的单次报名测试：它仍应得到一次 ENROLLED 和一次 CONFLICT。若两个测试都得到 FULL，检查是否把重试误加进了单次入口。

## 验收

使用 JDK 21，在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/architecture/starter -am test
mvn -B -pl exercises/extensions/architecture/solution -am test
```

完成前四课并启用全部练习后，两套模块各应通过 20 项测试：内存 8 项、JDBC 8 项、重试策略 4 项。若只有 JDBC 失败，检查事务边界和条件更新；若两组同时超时，先检查屏障和任务提交顺序。

本次验收覆盖两名请求者、一次冲突和 H2 的事务行为。更多并发写入者可能在第二次尝试时仍有冲突，因此业务调用方仍须处理 CONFLICT。
