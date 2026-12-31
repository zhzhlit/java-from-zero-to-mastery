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
