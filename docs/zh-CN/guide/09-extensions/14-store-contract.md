# 报名存储契约与并发验证

[上一课](./13-jdbc-roster.md)让两个适配器依次写入同一版本。这次让两名学员同时报名只剩一个名额的课程 A。问题是：如果两人都读到了空名单，落选者应该收到 FULL 还是 CONFLICT？

## 一份契约，两种实现

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/architecture)把共同断言放进 StoreContract 接口的 JUnit 默认方法。EnrollmentTest 提供 MemoryStore，JdbcStoreTest 提供连接 H2 的 JdbcStore。每个测试都从相同的初始名单出发：

- A 容量为 1，版本为 0，尚无人报名。
- B 容量为 2，版本为 7，已有 bob。直接提交版本 9 必须失败，原名单和版本不变。
- 对不存在的课程调用 replace 不能顺便创建课程。

SQL 异常回滚仍由 JdbcStoreTest 单独验证。共同契约只检查调用者能观察到、两种实现都承诺的行为。

## 控制读取顺序

只同时启动两个线程还不够。若 alice 已经提交，bob 才开始读取，bob 返回 FULL 完全正确，但冲突分支没有运行。

在 starter 的 StoreContract.afterBothReads 中包装 Store。两个线程共用一个参与方为 2 的 CyclicBarrier。每次 find 先取得快照，再在屏障等待，最后返回原快照；replace 直接委托。屏障必须放在适配器返回之后，避免持有内存锁等待另一个读者。设置等待超时，中断时恢复中断标志并让测试失败。

此时两人都从版本 0 构造版本 1。先写入的人得到 ENROLLED，另一人得到 CONFLICT。不要固定谁先成功，要核对最终名单只有成功者且版本恰好为 1。重试时直接使用原存储，不再经过双人屏障：成功者重复报名得到 ALREADY_ENROLLED，另一人重新读取才得到 FULL。

## 验证

完成前两课，解除 EnrollmentTest 和 JdbcStoreTest 的类级禁用，再移除 onlyOneWriterClaimsTheLastSeat 方法上的禁用。使用 JDK 21 在仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/architecture/starter -am test
mvn -B -pl exercises/extensions/architecture/solution -am test
```

本课在两组中各验证 5 项，其中 2 项来自共同契约。后续综合验收新增的三个 retry 测试此时可保持禁用。这里验证的是特定读写顺序下的内存实现和 H2，不涵盖所有数据库隔离级别。
