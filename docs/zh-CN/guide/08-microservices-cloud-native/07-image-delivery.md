# 构建镜像与归档交付

## 本章目标

承接 [Flyway 与数据库版本迁移](./06-flyway-migrations.md)，区分源码、JAR、镜像和工作流制品。沿用 service-health-basics，完成从已验证构建到独立下载运行的链路，不引入镜像仓库账号或生产部署。

练习见 [模块 README](https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/service-health-basics#readme)。starter 补齐 Dockerfile 的非 root 权限、revision/source 标签及前置练习，再启用 ContainerImageIT；归档方法还需移除独立的 @Disabled，可与前章容器练习分开完成。

## 三种身份不要混用

- Git revision 描述检出的源码；工作区未提交修改不会被 HEAD 覆盖。
- 本地 image ID 标识镜像配置及其内容关联；save/load 后应保持一致。
- tar 的 SHA-256 描述归档文件字节；与镜像 ID、registry manifest digest 不是同一个值。

Docker tag 是可变名字，即使用完整 Git SHA 作标签也可能被覆盖。OCI 的 revision 和 source 标签用于追溯声明，不提供可信签名。CI 通过 github.sha 记录 checkout 的提交；PR 工作流可能验证合并提交，不能随意写成来源分支 HEAD。

## 先验证，再导出

现有 CI 先执行 Java、Redis、容器、Compose/Flyway、中间件冒烟、链接和文档构建。任一失败都不进入成功制品导出。

随后用相同工作区的 exec JAR 构建服务镜像，生成三份文件：

| 文件 | 用途 |
| --- | --- |
| service-image.tar | docker image save 导出的镜像归档 |
| service-image.tar.sha256 | 归档的 SHA-256 校验记录 |
| image-id.txt | 构建时本地 image ID，供加载后核对 |

它们通过 upload-artifact 保存 7 天；大 tar 关闭二次压缩以减少 CPU 开销。制品是工作流运行的产物，不是公开镜像仓库或永久发布版本。

参考 [GitHub 工作流制品](https://docs.github.com/en/actions/tutorials/store-and-share-data)和 [upload-artifact](https://github.com/actions/upload-artifact)。

## 独立消费，不重新构建

verify-delivery 使用 needs: verify 等待前置作业成功，在新 runner 下载指定名称的归档，不 checkout、不重新编译、不 docker build。

消费端先严格执行 sha256sum --check，再 load；核对 image ID 和 revision 后，以非 root、只读根、受限资源及宿主回环端口运行。探针轮询有时间上限，不以容器 running 或固定等待几秒代替 readiness。随后请求课程 API，最后删除自身容器。

校验文件与 tar 一起被恶意替换时，普通哈希不能识别可信来源；本章不提供签名、供应链证明或漏洞扫描。加载镜像等于信任其中的代码，不能从不可信来源随意下载并运行。

## 本地验证

```bash
mvn -B -pl exercises/service-health-basics/starter,exercises/service-health-basics/solution -am clean verify
mvn -B -pl exercises/service-health-basics/solution -am verify -Pcontainer-it
```

默认仍为 14 项普通测试及 6 项 JAR 集成测试；Docker profile 运行 4 项真实容器测试。新增用例 save 到临时目录、删除自己创建的标签，再 load 并核对 ID、标签、UID 和 HTTP。失败不能改成跳过 Docker 或忽略错误。

手动导出、校验和加载命令见模块 README。macOS 使用 shasum -a 256，Linux/CI 使用 sha256sum。本地归档只代表实际验证的平台，ARM64 归档不能直接作为 AMD64 运行证据。测试只清理自身标签与容器，不执行全局 prune。

## 复习与下一步

- 为什么固定 Git SHA 标签仍不代表 Docker tag 不可变？
- image ID 和 tar SHA-256 分别能发现什么变化？
- 为什么交付验证作业不应该重新 build？
- 为什么制品上传成功不能称为生产部署完成？

下一步按[学习路线](../../roadmap/index.md)进入指标与可观测性，补充服务运行时的证据。
