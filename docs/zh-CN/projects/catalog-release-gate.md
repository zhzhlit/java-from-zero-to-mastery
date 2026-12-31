---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：目录发布前门禁演练

## 学习目标

把离线目录兼容审查放在任何停服动作之前，验证拒绝、正常换版和回退的完整顺序。

## 前置知识

完成[目录换版与回退联调](./catalog-snapshot-rollover.md)和[目录换版兼容审查](./catalog-upgrade-check.md)。

## 真实问题场景

有离线预检命令不等于发布受到保护。如果脚本先停止服务，再检查兼容性，本来可以事先排除的候选也会造成中断。

## 验收任务

从只包含 `JAVA-BASICS` 和 `JAVA-CORE` 的演示目录读取本次基线。构造两份合法候选：第一份漏掉 `JAVA-BASICS`；第二份保留两门课，只更新核心课标题。

| 阶段 | 可观察结果 |
| --- | --- |
| 不兼容候选 | 打包 JAR 返回 `4`，点名缺失课程；不调用停服，原 ETag 继续命中，两门课和进度仍可读 |
| 兼容候选 | 打包 JAR 返回 `0`；只重启目录进程，旧标签失效，Web 读到新正文，仍保留另一门课 |
| 回退 | 恢复内置快照，原标签和正文恢复，用户进度不变 |

## 可运行代码

使用 JDK 21 和 Node.js，从仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution -am verify
node --test flagship-project/service-review/solution/review.test.mjs
```

联调用真实 JAR 审查基线和候选，预检超时或意外退出都不会触发停服。符合兼容要求时才交给换版步骤；随后用 HTTP 实测新内容，而不是把预检成功当成发布成功。

## 动手练习

完成 service-review starter 中的 `promoteCatalog` 和 `reviewCatalogRollover`，启用对应测试。检查拒绝路径的停服次数是否确实为零，再补齐候选目录后重试。

## 最佳实践及边界

演练只使用本机三服务和临时测试文件，不会部署远端环境。生产执行需要与当前在线版本一致的完整基线，并部署审查通过的同一份文件；服务重启后的检查和回退仍须独立执行。

## 本章总结

先审查再停服，当场验证拒绝未改变服务；切换之后，用正文、标签和状态证明发布结果。
