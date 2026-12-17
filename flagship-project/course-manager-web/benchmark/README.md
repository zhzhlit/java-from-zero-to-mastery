# 课程搜索基线

使用 Java 21、Node.js 22 和 k6。所有命令从仓库根目录运行。只测试本地专用实例，使用内存库，不改动日常学习数据。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am package
java -Xms256m -Xmx256m -XX:ActiveProcessorCount=4 \
  -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar \
  --server.port=18090 --spring.datasource.url=jdbc:h2:mem:catalog \
  --spring.sql.init.data-locations=file:flagship-project/course-manager-web/benchmark/catalog.sql \
  --course.stats.enabled=false
```

另开终端执行预热和三轮采样。确保目标是上述服务，任一阈值失败就停止，不记录为有效基线。

```bash
bench=flagship-project/course-manager-web/benchmark
k6 run --quiet --no-usage-report -e WARMUP=1 "$bench/catalog.js"
for round in 1 2 3; do
  k6 run --quiet --no-usage-report "$bench/catalog.js" || break
done
```

完成后用 Ctrl+C 停止临时服务。测试结果和排查方法见[中文课程](../../../docs/zh-CN/projects/catalog-baseline.md)。

## 练习

补齐 `starter/page.mjs` 的 `validPage`，移除同目录测试的 `.skip`。要求识别错误页、错误总数、缺行、重复、乱序和字段不符。先用 Node.js 运行契约测试，再在上述服务运行时选择 starter 预热。默认脚本使用 solution。

```bash
node --test flagship-project/course-manager-web/benchmark/*/page.test.mjs
k6 run --quiet --no-usage-report -e EXERCISE=starter -e WARMUP=1 flagship-project/course-manager-web/benchmark/catalog.js
```
