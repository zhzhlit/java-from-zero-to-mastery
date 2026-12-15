# 主项目实战：Redis 课程详情缓存

课程标题和课节列表对所有学习者相同，完成状态却因人而异。本节只缓存 `GET /api/courses/{code}` 的公开详情。分页、个人进度、写入前的课节归属校验仍从 H2 读取。即使缓存尚未过期，后端也不能用旧课节列表决定是否接受写入。

## 先运行默认练习

在仓库根目录执行。默认不创建 Redis 客户端，测试使用 Mockito 模拟命中、未命中、异常和损坏的数据。

```bash
mvn -B -pl flagship-project/course-manager-web/solution -am verify
```

在 starter 中补齐 `CourseService` 和 `CourseDetailCache.find`，移除对应练习的 `@Disabled` 后验证 starter。参考[共享缓存练习](../guide/06-middleware-distributed/02-redis-cache.md)，这次缓存的是完整 JSON 而非标题。

1. 关闭缓存时直接调用原服务；开启时去除编号两端空白并用 `Locale.ROOT` 转大写。
2. 用命名空间、结构版本和课程编号组成键。命中时反序列化详情并检查编号。不认识的数据按未命中处理。
3. 查库成功后用一条 `SETEX` 同时写入内容和 60 秒有效期。不存在的课程仍返回 404，不写缓存。
4. Redis 读失败时记录警告，直接查库，不再尝试回填；写失败时仍返回查库结果。不要把数据库异常当成缓存异常。

## 本机验收

使用独立练习实例，不连接共享业务 Redis。已安装 Redis 7.4 的机器可以在第一个终端前台运行：

```bash
redis-server --bind 127.0.0.1 --protected-mode yes --port 16389 --save '' --appendonly no --maxmemory 16mb --maxmemory-policy allkeys-lru
```

第二个终端在仓库根目录启动后端：

```bash
java -jar flagship-project/course-manager-web/solution/target/course-manager-web-solution-0.8.15-SNAPSHOT-exec.jar \
  --course.cache.enabled=true --course.cache.port=16389 --course.cache.namespace=lab
```

在第三个终端依次执行：

```bash
url=http://127.0.0.1:8080/api/courses
key=lab:detail:v1:JAVA-CORE
curl -fsS "$url/java-core"
redis-cli -p 16389 GET "$key"
redis-cli -p 16389 TTL "$key"
curl -fsS "$url/JAVA-CORE"
redis-cli -p 16389 DEL "$key"
curl -fsS "$url/JAVA-CORE"
redis-cli -p 16389 TTL "$key"
```

首次读取后键中应有课节详情，不能包含个人完成状态。再次读取使用同一个键，命中不续期。删除指定键后下一次读取重新填充，有效期回到约 60 秒。停止 Redis 再请求同一地址，应仍返回详情，后端打印读取失败警告。

默认命名空间来自应用名，starter 和 solution 不共用。多个数据库共用一个 Redis 时要分配不同命名空间。当前没有修改课程内容的 HTTP 接口；若直接修改 H2，旧详情最多可保留到过期。后续引入编辑功能时应在事务提交后失效对应键。

下一步：[课程搜索与排序](./course-search.md)。
