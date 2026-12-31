# JDBC 名单适配器与事务回滚

[上一课](./12-enrollment-ports.md)用内存保存名单。这次保持 Enrollment 不变，把 MemoryStore 换成 JdbcStore。用例仍只需要读取快照和按版本替换两项操作。

## 一次查询还原快照

[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/architecture)在 JdbcStoreTest 中创建两张 H2 表。roster 以课程编号为主键，记录容量和版本；membership 以课程编号和学员编号为联合主键。

使用 LEFT JOIN。查不到任何行代表课程不存在；查到课程但 learner 为空代表课程存在且无人报名。用内连接会把这两种情况混在一起。

## 用更新行数判断冲突

提交版本 8 时，只有当前版本为 7 的课程可以被更新：

```sql
UPDATE roster SET capacity=?, revision=? WHERE course=? AND revision=?
```

关闭自动提交，先执行条件更新。受影响行数为零表示缺少对应版本，回滚并返回 false，不能继续删除成员。更新成功才删除旧名单、批量插入新名单，最后提交。这种整份替换适合本课的小名单，大班级需要考虑写入成本。

SQL 异常不是版本冲突。测试把 learner 列限制为 16 个字符，用 17 个字符触发插入失败。此时版本已经更新、原名单也已删除，但都尚未提交。回滚后通过另一连接检查课程 B，版本应仍为 7，成员仍只有 bob。若回滚本身失败，保留原异常并附加回滚异常。

## 练习与验证

在 starter 实现 JdbcStore 的两个方法，完成上一课的报名规则并解除 JdbcStoreTest 禁用。使用 JDK 21 执行：

```bash
mvn -B -pl exercises/extensions/architecture/starter -Dtest=JdbcStoreTest test
mvn -B -pl exercises/extensions/architecture/solution -am test
```

检查三个结果：空班可以报名；另一个适配器提交旧版本不能覆盖已成功报名的学员；插入失败时版本和名单同时恢复。这里验证的是 H2 上的顺序交错，不代表其他数据库的并发行为。
