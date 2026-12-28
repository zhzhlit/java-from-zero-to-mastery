# 命令行工具交付验收

[清单检查](./01-jar-inspector.md)、[目标版本判断](./02-jar-release.md)和[嵌套依赖扫描](./03-boot-libraries.md)都通过了单元测试。如果打包时漏了 Main-Class，直接调用 JarInspector.run 的测试还能通过，但学习者拿到的 JAR 却启动不了。

这次把最终交付给用户的文件当作测试对象。用 JDK 21 在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/jar/solution -am clean verify
```

## 从报告确认测了什么

打开 `exercises/extensions/jar/solution/target`。surefire-reports 中的三个 Test 类共九项，检查方法行为。failsafe-reports 中的 JarInspectorIT 有三项，验证实际命令。查看它的文本报告，确认 Tests run 为 3，Failures、Errors 和 Skipped 均为 0。

父 POM 在打包阶段写入工具入口，再由 Failsafe 在 integration-test 阶段执行测试，在 verify 阶段检查结果。测试通过系统属性 `inspector.jar` 获取当前模块构建的 JAR 路径，不在测试中写死文件名、版本号或 solution 目录。

## 三项测试，五次启动

| 场景 | 输入 | 退出码 | 还要检查什么 |
| --- | --- | --- | --- |
| 清单启动 | 带空格的相对路径 | 0 | 标准输出含工具入口，标准错误为空 |
| 参数与读取失败 | 无参数 | 2 | 用法写到标准错误 |
| 参数与读取失败 | 不存在的文件 | 1 | 读取错误写到标准错误 |
| 嵌套版本检查 | 目标 21 | 0 | 检查数量非零，不兼容数为零 |
| 嵌套版本检查 | 目标 17 | 3 | 标准输出指出嵌套 JAR 和类路径 |

最后两次使用同一个临时归档：把刚打包的工具放在 BOOT-INF/lib/tool.jar 下。这里模拟的是依赖布局，不是完整的 Spring Boot 应用。两次启动都使用 JDK 21，变化的是检查目标。若只断言非零退出，找不到入口也会被误判成成功识别了版本问题。

## 实现启动器

完成[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/jar)前三课，再进入 starter 测试目录的 JarInspectorIT。已有准备方法会把本模块的产物复制到临时目录，文件名含空格。

1. 从 java.home 定位当前 JDK 的 java 或 java.exe。把程序、-jar、工具路径和每个参数分别加入列表，不拼接 shell 命令。
2. 用 ProcessBuilder 设置临时工作目录。将标准输出和标准错误重定向到两个不同文件，避免合并后无法判断诊断信息写到了哪里。
3. 等待进程退出，最多 15 秒。超时或中断时清理仍存活的子进程，终止后也要有限等待。不要把测试超时映射为工具的业务退出码。
4. 返回真实退出码和两份文件内容。解除类上的 `@Disabled`，执行：

```bash
mvn -B -pl exercises/extensions/jar/starter -am clean verify
```

## 交付练习

写一份简短的工具交付记录，包含 JDK 版本、提交号、验证命令、三项集成测试结果以及一条失败诊断。若单元测试全绿而启动失败，先查看子进程错误和打包清单，再检查工作目录与参数。不要把测试改为直接调用 main：它会在当前测试 JVM 内执行 System.exit，也绕过了清单入口。
