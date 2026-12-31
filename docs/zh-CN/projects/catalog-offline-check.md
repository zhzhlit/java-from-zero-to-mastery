---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：离线预检目录快照

## 学习目标

用正式服务 JAR 验证拟上线的 JSON 快照，尽量在影响在线服务之前发现数据与配置错误。

## 前置知识

完成[外部目录快照](./catalog-external-snapshot.md)和[目录换版与回退联调](./catalog-snapshot-rollover.md)。

## 真实问题场景

等到关闭当前目录进程后才发现文件有坏行，会把一个可提前处理的数据问题变成停服。维护者应先检查同一个待发布文件是否能被实际 JAR 接受。

## 原理与设计思想

预检以非 Web 模式启动 Spring 上下文，使用与服务相同的目录加载、文件校验和响应预生成逻辑。它要求显式提供文件，成功后输出准备就绪的课程数并关闭上下文，不启动 HTTP 服务，也不写入快照。

| 退出码 | 含义 |
| --- | --- |
| 0 | 文件有效，目录响应快照已在内存中准备完成 |
| 2 | 缺少文件路径或参数格式错误 |
| 3 | 文件无法读取、内容无效或装配失败；查看 stderr |

## 可运行代码

使用 JDK 21，从仓库根目录执行：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am verify
jar=flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar
file=flagship-project/catalog-service/solution/src/test/resources/catalog-external-fixture.json
java -jar "$jar" --check-catalog-snapshot "$file"
```

预期输出 `Validated catalog courses: 1` 并退出。不带预检参数启动 JAR 时，应用仍按正常方式提供 HTTP 服务。

## 动手练习

实现 catalog-service starter 中的 CatalogSnapshotCheck，启用 CatalogSnapshotCheckTest。用一份合法文件、缺失路径和空目录分别验证输出流与退出码。

## 最佳实践及边界

预检不替代生产健康检查、网关联调或换版验收。文件通过后仍可能被修改；部署时应使用同一份已验收文件，并让正式启动重新校验。

## 面试与复习题

为什么预检应复用正式服务的目录构建逻辑，而不是另写一个宽松解析器？预检通过能证明哪些事，不能证明哪些事？

## 本章总结

先用待部署的程序读取待部署的数据，把数据问题提前发现，再进入实际换版。

## 下一步

在[目录换版兼容审查](./catalog-upgrade-check.md)中检查合法候选是否还保留上一版的公开标识。
