---
status: learning-ready
javaVersion: "21"
verifiedAt: "2026-12-31"
---

# 开源协作：自动验证二进制兼容性

## 学习目标

把“用旧接口编译、用新版运行”变成 Maven 自动验证，让评审者不必手工准备两个版本。

## 前置知识

完成[第 134 课](./23-contribution-compatibility.md)，理解为什么已编译客户端需要找到原来的方法描述符。

## 真实问题场景

如果删掉 pages(int, int)，只留 pages(long, int)，客户端的源码仍可能通过自动拓宽重新编译。因此，用新版源码编译客户端不能证明旧字节码仍可运行。

## 核心概念

编译类路径决定客户端写入哪个方法描述符；运行类路径决定该描述符最终由哪个类提供。两者必须分开。

## 原理与设计思想

LegacyClientTest 在两个临时目录中分别生成旧 API 桩和客户端。客户端编译时只看到桩，因此引用 pages(int, int)。运行时子加载器只包含客户端字节码，父加载器提供新版 PageCounts。旧桩故意不能运行，防止错误配置混入运行路径后给出假阳性。

## 可运行代码

在[配套练习](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions/contribution)完成 starter 的 LegacyClientTest：用 JavaCompiler 明确指定输出目录和编译类路径，检查编译结果，再加载并执行旧客户端。启用测试后使用 JDK 21：

```bash
mvn -B -pl exercises/extensions/contribution/starter -am test
mvn -B -pl exercises/extensions/contribution/solution -am test
```

预期共 8 项测试通过，其中旧客户端应得到 1073741824。

## 常见错误与排查

若编译失败，先看 JavaCompiler 的诊断和类路径。若测试报 NoSuchMethodError，检查旧描述符是否从新版消失。反射调用可能用 InvocationTargetException 包装错误，需查看其 cause。

## 最佳实践及边界

本练习只固定一个 API 签名和一个可观察结果。对真实发布，优先使用已发布的旧版本产物作为基线，并增加代表性客户端。不要在每次发布新版时用新签名重写旧基线。

## 分级练习

- 基础：画出各阶段能访问的类目录。
- 进阶：实现编译与加载，保留诊断信息并关闭文件管理器和加载器。
- 挑战：在本地临时移除 int 入口，只运行 LegacyClientTest，确认失败来自链接而不是编译；随后恢复入口。

## 面试与复习题

为什么只断言反射查到了同名方法不够？为什么运行时不能把旧 API 桩放进子加载器？

## 本章总结

兼容性回归应固定旧消费者的编译输入，并用实际执行确认新版确实提供原入口。

## 下一步

在 PR 验证栏写明旧基线、运行时加载的新产物和已覆盖的签名，不把一次局部通过写成全库兼容。
