---
status: learning-ready
javaVersion: "21"
verifiedAt: "2027-01-01"
---

# 主项目实战：目录响应正文的传输基线

## 学习目标

用等量请求量化条件 GET 节省的响应正文字节，区分可复现的测量和未经验证的性能结论。

## 前置知识

完成[网关转发公开目录条件请求](./gateway-conditional-get.md)，了解[压测基线](./catalog-baseline.md)对输入条件的要求。

## 原理与设计思想

在真实的目录、Web 和网关服务运行时，对同一个公开课程做五组配对请求。每组先普通 GET，要求 `200` 且正文与主项目基线一致，再用这次拿到的标签发起条件 GET，要求 `304` 且无正文。不接受错误状态码或内容变化导致的低字节数。

正文按二进制缓冲区的字节长度计数，不按 JavaScript 的字符串长度，也不按 `Content-Length` 猜测。两个请求模式的样本数相同，报告单独列出各自字节总和。

## 可运行代码

使用 JDK 21 和 Node.js，在仓库根目录执行：

```bash
mvn -B -pl flagship-project/course-gateway/solution,flagship-project/course-manager-web/solution,flagship-project/catalog-service/solution -am verify
node flagship-project/service-review/solution/measure-catalog-transfer.mjs
```

| 报告字段 | 含义 |
| --- | --- |
| `samplesPerMode` | 每种模式的请求数，默认是 5 |
| `unconditionalBytes` | 普通 GET 正文的字节总数 |
| `revalidatedBytes` | 标签匹配后的正文字节总数，预期为 0 |
| `savedBodyBytes` | 两种模式的正文字节总数之差 |

## 动手练习

在 service-review 的 starter 中实现 `measurePair`，运行测量脚本，记录实际输出。再运行已有的三服务联调，确认新测量不影响停服和恢复验收。

## 测量边界

报告只统计客户端读到的响应正文，不含请求、响应头、连接开销，也不是压缩后的线上字节。五组本机顺序请求不构成延迟或吞吐量实验，且不说明服务端免去了序列化。

## 面试与复习题

为什么不直接比较两组请求的 JavaScript 字符数？若服务端在测量中更新了数据，为什么不能把这次结果当作稳定内容的基线？

## 本章总结

先固定样本和成功条件，再把数字限制在实际测过的范围内。

## 下一步

在[预生成目录响应快照](./catalog-response-snapshots.md)中减少每个请求的序列化工作，再用本课脚本核对传输契约不变。
