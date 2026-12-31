# 课程报名架构练习

[第 123 课](../../../docs/zh-CN/guide/09-extensions/12-enrollment-ports.md)使用 Java 21 和 JUnit 验证报名规则与存储端口，不需要启动 Spring 或数据库。

在 starter 补齐 Enrollment.enroll 和 MemoryStore.replace，移除 EnrollmentTest 的禁用标记。在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/architecture/starter -am test
mvn -B -pl exercises/extensions/architecture/solution -am test
```

同一学员重复报名优先于满员判断。只有成功写入才返回 ENROLLED；版本冲突不能覆盖新名单，也不能直接断定已满。

## JDBC 名单存储

[第 124 课](../../../docs/zh-CN/guide/09-extensions/13-jdbc-roster.md)使用测试范围的 H2，无需外部数据库。实现 starter 的 JdbcStore.find 和 replace，解除 JdbcStoreTest 禁用，沿用上面的测试命令。验证空名单、版本冲突与写入失败后的完整回滚。

## 共用存储契约

[第 125 课](../../../docs/zh-CN/guide/09-extensions/14-store-contract.md)让 EnrollmentTest 和 JdbcStoreTest 继承相同的 JUnit 测试。完成前两课后，在 starter 的 StoreContract 中实现 afterBothReads，移除并发方法的禁用标记。运行上面的命令，两种适配器应各通过 5 项测试。

## 有限重试

[第 126 课](../../../docs/zh-CN/guide/09-extensions/15-enrollment-retry.md)在原有单次报名逻辑上实现 Enrollment.enrollWithRetry。完成 starter 后解除 EnrollmentRetryTest 禁用。总尝试次数含首次调用，仅在 CONFLICT 时重读名单。

## 综合验收

[第 127 课](../../../docs/zh-CN/guide/09-extensions/16-enrollment-review.md)把有限重试接入两种存储的并发契约。修改 starter 的 StoreContract，让 afterBothReads 只同步第一对快照，实现 raceWithRetry 并解除三个 retry 测试的禁用。完成全部五课后，EnrollmentTest、JdbcStoreTest、EnrollmentRetryTest 应分别通过 8、8、4 项测试。
