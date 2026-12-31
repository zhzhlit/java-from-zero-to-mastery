---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 开源协作：公共 API 兼容性

## 学习目标

扩展已有方法的输入范围，保留原有调用入口，并分别检查源码、JVM 方法签名与调用结果。

## 前置知识

完成[第 133 课](./22-contribution-repro.md)，理解整数除法和方法重载。

## 真实问题场景

以前分页总量保存在 int 中。新调用方需要传入 long 总量，且页数也可能超出 int。直接把旧方法替换成 long 版本，会影响仍使用旧签名的调用者。

## 核心概念

源码兼容关注旧代码能否重新编译；二进制兼容关注已编译的调用者能否链接；行为兼容关注原输入是否仍得到相同结果和异常。

## 原理与设计思想

保留 pages(int, int) 返回 int，新增 pages(long, int) 返回 long。旧方法可显式把 total 转成 long 后委托，避免两个实现逐渐分叉。合法的 int 总量下，页数不会超过总量，收窄转换不会丢失数据。不要只改返回类型：Java 不允许靠返回类型区分重载。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)实现两个入口，启用 starter 的 PageCountsCompatibilityTest。用 JDK 21 在仓库根目录执行：

```bash
mvn -B -pl exercises/extensions/contribution/starter -am test
mvn -B -pl exercises/extensions/contribution/solution -am test
javap -s -classpath exercises/extensions/contribution/solution/target/classes io.github.javamastery.exercises.contribution.PageCounts
```

核对旧描述符 `(II)I` 仍在，新描述符是 `(JI)J`。测试通过方法引用检查原入口仍返回 int，并覆盖 Long.MAX_VALUE、超出 int 的页数和非法参数。

## 常见错误与排查

委托时若省略 long 转换，两个 int 参数会再次进入旧方法，造成递归。计算 long 页数时仍不要把总量和页大小先相加，否则到了 Long.MAX_VALUE 会再次溢出。

## 最佳实践及边界

方法描述符只是局部证据。发布真实库时，还应检查公开类型、可见性和行为，并尽量用旧版本编译客户端，换上新版本运行。

## 分级练习

- 基础：用 javap 找到两个描述符。
- 进阶：让两个入口共用校验和计算，核对 7 项测试。
- 挑战：用第 133 课的源码编译只调用旧入口的客户端，仅替换运行时类路径，观察结果是否一致。

## 面试与复习题

为什么把 int 参数改成 long 后，一些旧调用仍能重新编译，原本编译好的客户端却可能无法运行？

## 本章总结

兼容扩展应保留原入口和行为，并单独验证新范围的边界。

## 下一步

把方法签名对照、旧行为回归和新增边界的结果写进 PR 验证说明。
