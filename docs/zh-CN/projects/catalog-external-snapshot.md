---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：启动时加载外部目录快照

## 学习目标

让目录数据可以作为本地文件独立交付，同时保持应用启动、目录完整性和既有 ETag 行为。

## 前置知识

完成[预生成目录响应快照](./catalog-response-snapshots.md)和[拆出只读课程目录服务](./catalog-service.md)。

## 真实问题场景

维护者只想调整公开课程的标题或课节，却要重新打包应用。可以在启动时加载一份可信的本地 JSON，但路径填错时不能悄悄使用另一份目录。

## 原理与设计思想

未配置 `course.catalog.snapshot-file` 时沿用内置演示数据；配置后完整替换，而不是合并。读取限制为 1 MiB，并校验非空课程列表、唯一的课程编号、课程与课节的必填字段、课节编号和正整数时长。路径不可读或文件无效会阻止启动；通过后才一次性生成响应正文与标签。

文件在启动时读取，不是 API 上传入口，不扫描远程地址，也不自动热重载。只读目录的变更不会同步 Web 的 H2、Lucene 或个人进度。

## 可运行代码

使用 JDK 21，在仓库根目录构建并启动目录服务：

```bash
mvn -B -pl flagship-project/catalog-service/solution -am verify
file="$PWD/flagship-project/catalog-service/solution/src/test/resources/catalog-external-fixture.json"
java -jar flagship-project/catalog-service/solution/target/catalog-service-solution-0.8.15-SNAPSHOT-exec.jar \
  "--course.catalog.snapshot-file=$file"
```

另开终端执行：

```bash
curl -i http://127.0.0.1:18081/catalog/courses/CUSTOM
curl -i http://127.0.0.1:18081/catalog/courses/JAVA-CORE
```

预期第一条返回配置文件中的课节及 ETag，第二条返回 `404`。将路径改成不存在的文件重启，预期进程退出，不发布内置目录。

## 动手练习

实现 catalog-service starter 的 CatalogSource，并在 CatalogController 启动时读取可选路径。启用 CatalogSourceTest 和 CatalogExternalSnapshotTest，检查坏文件不会回退、有效文件的 `304` 仍能正常工作。

## 面试与复习题

为什么显式配置的文件无效时不应该回退？为什么读取上限应直接约束实际读取的字节，而不是只检查一次文件大小？

## 本章总结

把数据交付放在独立文件，仍在发布入口严格校验。只对完整且明确选定的目录生成快照。

## 下一步

做一次[目录换版与回退联调](./catalog-snapshot-rollover.md)，让旧的 Web 快照经历真正的目录更新和回滚。
