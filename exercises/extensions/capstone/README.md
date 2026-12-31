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
