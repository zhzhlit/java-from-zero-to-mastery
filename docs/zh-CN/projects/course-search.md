# 主项目实战：课程搜索与排序

在[课程工作台](./course-manager-ui.md)输入「Java 核心」并回车，目录应只剩 Java 核心综合复盘。搜索只筛选目录，不会自动切换正在学习的课程。清空输入后可继续查看全部课程。

## 从请求到结果

沿用[课程分页接口](./course-pagination.md)。省略关键词且按编号升序时继续执行数据库分页。有关键词或指定降序时，使用进程内的 Apache Lucene 10.3.1，不需要单独启动搜索服务或 Redis。

```bash
curl -fsSG http://127.0.0.1:8080/api/courses/catalog/pages \
  --data-urlencode 'q=Java 核心' -d 'order=DESC' -d 'page=1' -d 'size=1'
```

- `q` 最长 100 个字符，去掉首尾空白后搜索课程编号和标题。使用 [CJKAnalyzer 分词](../guide/06-middleware-distributed/09-search-basics.md)，所有有效词项都要命中。不是任意子串匹配。只有标点时返回空结果。
- `order` 只接受 `ASC` 和 `DESC`，默认升序。按唯一课程编号排序，而非按相关度排序。翻页时保持同一组查询条件。
- `total` 表示匹配总数。越过末页时保留总数，返回空的 `items`。非法排序或关键词过长返回 400。

## 索引如何重建

Spring 完成建表和数据初始化后，`CourseSearch` 从课程表读取公开摘要。将编号和标题写入文本字段，编号另存一份用于排序，返回值从存储字段读取。索引不含个人进度。搜索和建索引共用分析器，查询时不把用户输入当成 Lucene 表达式。

当前目录没有在线编辑接口。索引在进程内只读，重启后从 H2 重新构建，直接改库不会实时更新搜索结果。Redis 详情键失效也不会刷新索引。此实现适合小目录，深分页要先收集前面的命中项；大规模目录需要考虑游标和增量同步。

## 练习与验收

1. 后端 starter 补全 `CourseSearch` 的索引构建、分页和资源释放。完成原有课程服务后启用 `CourseManagerApiTest`，检查多词查询、无匹配、倒序及极大页码。
2. 前端 starter 的 `page` 方法用 `URLSearchParams` 传递关键词和排序。启用对应契约测试，确认包含空格和 & 的关键词不会拆成多个参数。
3. 在工作台将每页设为 1，搜索 java，切换到降序。第一页应为 JAVA-CORE，加载更多后出现 JAVA-BASICS。再搜 redis，应显示无匹配；清空后仍可继续学习。

在仓库根目录验证参考实现：

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
npm test --prefix flagship-project/course-manager-ui
npm run build --prefix flagship-project/course-manager-ui
```

下一步：[异步学习统计](./progress-stats.md)。
