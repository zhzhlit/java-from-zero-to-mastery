# 结业项目：课程目录导入

[第 138 课：课程目录导入预检](../../../docs/zh-CN/guide/09-extensions/27-capstone-catalog.md)

在 starter 完成 CatalogImport.inspect 并启用 CatalogImportTest。使用 JDK 21，在仓库根目录运行：

```bash
mvn -B -pl exercises/extensions/capstone/starter -am test
mvn -B -pl exercises/extensions/capstone/solution -am test
```

预期各通过 4 项测试。此阶段只预检目录，不写数据库或发布文件。

## 发布课程目录

[第 139 课：原子发布课程目录](../../../docs/zh-CN/guide/09-extensions/28-capstone-publish.md)实现 CatalogPublication.publish，完成上一课后启用 CatalogPublicationTest。沿用上面的命令，两课合计 8 项测试。

## 命令行交付

[第 140 课：可执行目录发布命令](../../../docs/zh-CN/guide/09-extensions/29-capstone-cli.md)实现 CatalogCli.run 并启用 CatalogCliTest。三课合计 12 项测试；使用 `mvn -B -pl exercises/extensions/capstone/solution -am package` 打包后可通过 `java -jar` 调用。

[第 141 课：可执行 JAR 端到端验收](../../../docs/zh-CN/guide/09-extensions/30-capstone-acceptance.md)实现 CatalogJarIT 中的子进程启动逻辑。使用 `mvn -B -pl exercises/extensions/capstone/solution -am verify` 打包并运行 4 项 JAR 验收，结果见 solution 的 `target/failsafe-reports`。

[第 142 课：只读目录预检命令](../../../docs/zh-CN/guide/09-extensions/31-capstone-check.md)实现 CatalogCli.check，沿用 `verify` 运行 15 项单元测试和 5 项 JAR 验收。

[第 143 课：目录发布回退演练](../../../docs/zh-CN/guide/09-extensions/32-capstone-recovery.md)完成 CatalogJarIT 的发布断言，记录已验收目录的快照，验证恢复后字节一致、坏快照被拒绝。solution 共运行 7 项 JAR 验收。

[第 144 课：独立验收交付 JAR](../../../docs/zh-CN/guide/09-extensions/33-capstone-delivery.md)完成 starter 的 `verify-catalog.sh`。CI 下载同一次运行上传的 JAR 和脚本，用 JDK 21 验证 CLI，无需源码、Maven 或 Docker。

[第 145 课：发布中的并发读验收](../../../docs/zh-CN/guide/09-extensions/34-capstone-visibility.md)完成 CatalogVisibilityTest 的快照比较，验证重开正式路径的读取者只能看到完整的旧版或新版。

[第 146 课：比较两版课程目录](../../../docs/zh-CN/guide/09-extensions/35-capstone-diff.md)实现 CatalogDiff 和 `--diff` 命令，检查两份合法目录的新增、删除和修改，不发布任何文件。

[第 147 课：UTF-8 输入兼容](../../../docs/zh-CN/guide/09-extensions/36-capstone-encoding.md)在 CatalogImport 中处理 UTF-8 文件开头的 BOM，验证比较不误报、发布始终输出无 BOM 的 UTF-8。

[第 148 课：综合交付验收](../../../docs/zh-CN/guide/09-extensions/37-capstone-review.md)从交付目录运行 `bash verify-catalog.sh catalog.jar`，验证同一个 JAR 完成基线发布、候选差异、拒绝坏输入与快照回退。
