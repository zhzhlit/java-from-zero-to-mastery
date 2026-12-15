# Maven 依赖审计与升级验证

CI 日志告诉我们测试跑了什么，但不一定说明 Maven 实际选了哪个依赖。依赖审计先盘点解析后的版本，再针对计划中的改动做兼容验证。本章继续使用 [starter/solution 练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci/deps)，无需 Docker。

## 看解析结果，不只看声明

| 证据 | 回答的问题 |
| --- | --- |
| POM、父 POM 或 BOM | 版本、scope 和依赖管理规则在哪里声明？ |
| 同一模块的两份解析树 | 哪些坐标实际新增、消失或变化？是直接引入还是经其他依赖传入？ |
| 上游公告或组织使用的扫描报告 | 解析出的版本是否落在受影响范围？扫描覆盖了哪类依赖和哪个产物？ |
| 回归测试 | 目标模块的现有行为在候选依赖下是否仍然通过？ |

Maven 会处理传递依赖和版本仲裁，父 POM 或 BOM 也能管理最终版本。可查 [Maven 依赖机制](https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html)。不能只搜索一个子模块的 POM，也不能用一次测试通过代替安全公告或扫描。

## 复现一次升级

在仓库根目录操作，使用 Java 21 和 Node 22。当前 JDBC solution 从父 POM 取得 H2 的测试依赖版本。用命令行属性暂时复原旧基线，再用仓库默认值作为候选，不修改 POM：

```bash
audit_dir="$(mktemp -d)"
tree_goal=org.apache.maven.plugins:maven-dependency-plugin:3.8.1:tree

mvn -B -pl :jdbc-basics-solution "$tree_goal" \
  -DoutputType=json -DoutputFile="$audit_dir/baseline.json" -Dh2.version=2.2.220

mvn -B -pl :jdbc-basics-solution "$tree_goal" \
  -DoutputType=json -DoutputFile="$audit_dir/candidate.json"

node exercises/ci/deps/solution/compare-trees.mjs \
  "$audit_dir/baseline.json" "$audit_dir/candidate.json"
```

先确认两次 Maven 命令成功。正常只看到 `com.h2database:h2:jar` 从 `2.2.220` 变为 `2.3.232`，两边都是直接依赖、scope 都是 `test`。这两个版本只用于复现一次已知差异，不是生产版本推荐。实际升级应比较同一模块、同一 profile 和筛选条件下的两个版本；一次只导出一个模块，不给多个模块使用同一个输出文件。

用 [Dependency Plugin 的 JSON 输出](https://maven.apache.org/plugins-archives/maven-dependency-plugin-3.8.1/tree-mojo.html)生成可比较快照。不要在对比时开启 verbose；文本树可单独用来解释为什么某个版本被仲裁丢弃。报告会保留选中节点的父路径，但不代表依赖在所有模块、profile 或打包产物中的完整来源。

## 用现有行为验证候选

```bash
mvn -B -pl :jdbc-basics-solution -am clean verify -Dh2.version=2.2.220
mvn -B -pl :jdbc-basics-solution -am clean verify
```

对照两次构建的测试结果，检查 JDBC 查询、写入和异常转换是否仍然通过。若基线已有失败，先定位它；若只有候选失败，结合依赖差异缩小范围。项目级版本替换还应验证其他受影响模块与真实运行环境，而不是仅看这一个 JDBC 模块。

本练习不联网查询漏洞库，也不检查 Maven 插件、容器系统包或实际 JAR 内容。真实告警需要记录坐标、选中版本、scope、引入路径、公告来源及扫描时间；只有按原范围重新扫描，才能说明该告警是否消失。报告成功退出仅表示对比完成，不代表“允许升级”。

动手练习：在 starter 中实现快照对比，再验证同版本依赖由 `test` 变为 `runtime` 时也会出现在差异中。

下一步学习 [蓝绿发布与回滚演练](./18-blue-green-release.md)。
