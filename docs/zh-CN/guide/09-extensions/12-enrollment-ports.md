# 课程报名的端口与适配器

一门课只剩一个名额。Alice 和 Bob 先后读到了同一份名单，两个人都判断可以报名。如果存储只提供无条件保存，后一次写入就会抹去前一次结果，两个调用者却都收到了成功。

这节课从这个具体问题出发设计接口。业务代码不需要知道数据放在哪里，但必须知道存储能否拒绝过时的写入。

## 先看依赖方向

打开[架构练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/architecture)的 solution：

- Enrollment 是报名用例。它接收课程编号和学员编号，决定是否可以报名。
- Roster 是一份名单快照，包含课程、容量、学员集合和版本。构造时用 Set.copyOf 隔离外部修改。
- Enrollment.Store 是用例定义的存储接口，也叫输出端口。find 读取快照；replace 只有在当前版本恰好比待写入版本小一时才可替换。
- MemoryStore 是实现该端口的内存适配器。调用方通过构造器将它传给 Enrollment，业务类无需创建具体存储。

这里的“端口”指业务需要的操作约定，与网络端口无关。先看规则需要什么保证，再决定接口形状。

## 谁来判断报名结果

| 场景 | 返回值 | 是否更新名单 |
| --- | --- | --- |
| 课程不存在 | NOT_FOUND | 否 |
| 学员已在名单中，即使班级已满 | ALREADY_ENROLLED | 否 |
| 新学员报名时已无名额 | FULL | 否 |
| 新名单成功替换旧版本 | ENROLLED | 是，版本加一 |
| 提交时存储版本已经变化 | CONFLICT | 本次不写入 |

编号不能为空或纯空白。报名用例先检查学员是否已在名单中，再检查容量。否则成功占到最后一个名额的学员重复提交时，会被误告知没有名额。

## 复现一次交错写入

1. Alice 读到课程 A 的空名单，容量 1，版本 0。
2. Bob 也读到版本 0，提交包含自己的版本 1，存储接受。
3. Alice 根据旧快照提交另一个版本 1。存储中的版本已经是 1，拒绝替换，返回 CONFLICT。
4. Alice 再读最新名单，这一次才得到 FULL。

内存实现将版本比较和写入放在同一个 synchronized 方法中。如果把这两个步骤拆开，即使各自加锁，也可能在两步之间被其他请求插入。这里的锁只保护同一个存储实例，不保证不同进程之间的互斥。

## 动手验证

使用 JDK 21，在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/architecture/solution -am test
```

查看 EnrollmentTest 中的 staleSnapshotCannotOverwriteTheLastSeat。测试用一个临时 Store 在返回旧快照前插入 Bob 的真实报名，再把 Alice 的写入转交同一个 MemoryStore。这样能稳定验证交错顺序，但不代表做过多线程压力测试。

补齐 starter 中的 enroll 和 replace，解除 EnrollmentTest 的禁用并执行：

```bash
mvn -B -pl exercises/extensions/architecture/starter -am test
```

思考：如果下一步换成数据库，哪一步需要检查受影响的行数？哪些满员与重复报名的规则可以原样保留？
