---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：目录换版兼容审查

## 学习目标

在部署前用当前线上的目录作为基线，识别候选目录中即将消失的课程和课节标识。

## 前置知识

完成[离线预检目录快照](./catalog-offline-check.md)和[目录换版与回退联调](./catalog-snapshot-rollover.md)。

## 真实问题场景

合法的候选文件中少了一门旧课，或把课节的 ID 改了。服务能加载它，但收藏链接、讲义引用或按旧 ID 使用目录的调用仍可能失效。

## 原理与设计思想

两份文件先按目录规则校验。以课程编号为键，检查候选目录是否保留该课程及其旧课节 ID。移动课节到另一门课与改 ID 同样属于移除。整门课程被移除时只报告课程，不重复列出它的每个课节；报告遵循基线顺序。新增、改标题、调整时长和重新排序不会触发本规则。

| 退出码 | 结果 |
| --- | --- |
| 0 | 上一版的课程和课节标识均保留 |
| 2 | 参数有误 |
| 3 | 任一文件无效或无法读取 |
| 4 | 文件均合法，但旧课程或课节标识被移除 |

## 可运行代码

在仓库根目录使用 JDK 21 构建后先比较同一份文件：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am verify
jar=flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
file=flagship-project/catalog-service/solution/src/test/resources/catalog-external-fixture.json
java -jar "$jar" --check-catalog-upgrade "$file" "$file"
```

预期输出 `Compatible catalog courses: 1`。实际换版时，第一份应是已上线版本，第二份才是待发布文件。

## 动手练习

完成 catalog-service starter 中的 CatalogCompatibility 和 CatalogSnapshotCheck，并启用 CatalogSnapshotCheckTest。先给候选新增课节，观察命令成功；再改掉一个已有 ID，观察退出码 4 和诊断。

## 最佳实践及边界

这是显式运行的离线审查，不修改文件或部署状态。它保证旧标识未被移除，不证明标题、时长或课程语义未改变，也不同步 Web 的进度数据。必须删除公开标识时，应先评估调用方并单独安排迁移。

## 面试与复习题

为什么不能用课程和课节数量代替标识检查？为什么交换基线与候选会改变结论？

## 本章总结

能加载和能兼容升级是两项不同的证据。上线前应用同一份候选数据分别验证这两件事。

## 下一步

让[发布前门禁](./catalog-release-gate.md)在停服之前执行双文件审查，并用实际请求核对拒绝、切换和回退。
