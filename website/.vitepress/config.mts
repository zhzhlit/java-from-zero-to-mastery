import { defineConfig } from 'vitepress'
import { fileURLToPath } from 'node:url'

const vuePackages = new Set(['vue', 'vue/server-renderer'])

export default defineConfig({
  title: 'Java 从零到精通',
  description: '以 Java 21 为基线的系统化 Java 学习项目',
  base: '/',
  srcDir: '../docs',
  outDir: './.vitepress/dist',
  rewrites: {
    'en/README.md': 'en/index.md'
  },
  vite: {
    plugins: [
      {
        name: 'resolve-vitepress-vue',
        enforce: 'pre',
        resolveId(source) {
          return vuePackages.has(source)
            ? fileURLToPath(import.meta.resolve(source))
            : null
        }
      }
    ]
  },
  locales: {
    root: {
      label: '简体中文',
      lang: 'zh-CN',
      link: '/'
    },
    en: {
      label: 'English',
      lang: 'en',
      link: '/en/'
    }
  },
  themeConfig: {
    i18nRouting: false,
    search: {
      provider: 'local'
    },
    nav: [
      { text: '首页', link: '/' },
      { text: '学习路线', link: '/zh-CN/roadmap/' },
      {
        text: 'Java 入门',
        items: [
          {
            text: '第一个 Java 程序',
            link: '/zh-CN/guide/01-getting-started/01-first-java-program'
          },
          {
            text: '开发环境与 IntelliJ IDEA',
            link: '/zh-CN/guide/01-getting-started/02-development-environment-and-idea'
          },
          {
            text: '变量与数据类型',
            link: '/zh-CN/guide/01-getting-started/03-variables-and-data-types'
          },
          {
            text: '流程控制',
            link: '/zh-CN/guide/01-getting-started/04-control-flow'
          },
          {
            text: '方法',
            link: '/zh-CN/guide/01-getting-started/05-methods'
          },
          {
            text: '数组',
            link: '/zh-CN/guide/01-getting-started/06-arrays'
          },
          {
            text: '字符串与 StringBuilder',
            link: '/zh-CN/guide/01-getting-started/07-strings-and-stringbuilder'
          },
          {
            text: 'IntelliJ IDEA 调试',
            link: '/zh-CN/guide/01-getting-started/08-debugging-with-intellij-idea'
          }
        ]
      },
      {
        text: 'Java 核心',
        items: [
          {
            text: '类与对象',
            link: '/zh-CN/guide/02-java-core/01-classes-and-objects'
          },
          {
            text: '封装',
            link: '/zh-CN/guide/02-java-core/02-encapsulation'
          },
          {
            text: '继承与多态',
            link: '/zh-CN/guide/02-java-core/03-inheritance-and-polymorphism'
          },
          {
            text: '接口',
            link: '/zh-CN/guide/02-java-core/04-interfaces'
          },
          {
            text: '异常处理',
            link: '/zh-CN/guide/02-java-core/05-exceptions'
          },
          {
            text: '集合',
            link: '/zh-CN/guide/02-java-core/06-collections'
          },
          {
            text: '泛型',
            link: '/zh-CN/guide/02-java-core/07-generics'
          },
          {
            text: '文件 I/O',
            link: '/zh-CN/guide/02-java-core/08-file-io'
          },
          {
            text: '日期与时间 API',
            link: '/zh-CN/guide/02-java-core/09-date-time-api'
          },
          {
            text: 'Lambda 与 Stream API',
            link: '/zh-CN/guide/02-java-core/10-lambda-streams'
          },
          {
            text: '枚举与常用标准库',
            link: '/zh-CN/guide/02-java-core/11-enums-standard-library'
          },
          {
            text: 'Java 核心综合复盘',
            link: '/zh-CN/guide/02-java-core/12-java-core-review'
          }
        ]
      },
      {
        text: '工程基础',
        items: [
          {
            text: '测试、Maven 与工程化验证',
            link: '/zh-CN/guide/03-engineering-foundation/01-testing-maven-ci'
          },
          {
            text: 'JUnit 5 专项练习',
            link: '/zh-CN/guide/03-engineering-foundation/02-junit5-testing-basics'
          },
          {
            text: '数据结构基础',
            link: '/zh-CN/guide/03-engineering-foundation/03-data-structures-basics'
          },
          {
            text: '算法入门',
            link: '/zh-CN/guide/03-engineering-foundation/04-algorithms-basics'
          },
          {
            text: '网络基础',
            link: '/zh-CN/guide/03-engineering-foundation/05-network-basics'
          },
          {
            text: '操作系统基础',
            link: '/zh-CN/guide/03-engineering-foundation/06-operating-system-basics'
          }
        ]
      },
      {
        text: '数据库与 Web',
        items: [
          {
            text: '数据库基础',
            link: '/zh-CN/guide/04-database-web/01-database-basics'
          },
          {
            text: 'JDBC 基础',
            link: '/zh-CN/guide/04-database-web/02-jdbc-basics'
          },
          {
            text: 'HTTP 基础',
            link: '/zh-CN/guide/04-database-web/03-http-basics'
          },
          {
            text: 'Servlet 基础',
            link: '/zh-CN/guide/04-database-web/04-servlet-basics'
          },
          {
            text: 'Web 基础综合复盘',
            link: '/zh-CN/guide/04-database-web/05-web-basics-review'
          }
        ]
      },
      {
        text: '企业级开发',
        items: [
          {
            text: 'Spring Boot 基础',
            link: '/zh-CN/guide/05-enterprise-development/01-spring-boot-basics'
          },
          {
            text: 'Spring Boot 配置',
            link: '/zh-CN/guide/05-enterprise-development/02-spring-boot-configuration'
          },
          {
            text: 'Spring Boot REST 校验',
            link: '/zh-CN/guide/05-enterprise-development/03-spring-boot-rest-validation'
          },
          {
            text: 'Spring Boot 分层架构',
            link: '/zh-CN/guide/05-enterprise-development/04-spring-boot-layered-architecture'
          },
          {
            text: 'Spring Boot JDBC 与事务',
            link: '/zh-CN/guide/05-enterprise-development/05-spring-boot-jdbc-transactions'
          },
          {
            text: 'Spring Boot 日志与请求追踪',
            link: '/zh-CN/guide/05-enterprise-development/06-spring-boot-logging'
          },
          {
            text: 'Spring Security 基础',
            link: '/zh-CN/guide/05-enterprise-development/07-spring-boot-security'
          },
          {
            text: '企业级开发综合复盘',
            link: '/zh-CN/guide/05-enterprise-development/08-enterprise-basics-review'
          }
        ]
      },
      {
        text: '中间件与分布式',
        items: [
          { text: '缓存基础', link: '/zh-CN/guide/06-middleware-distributed/01-cache-basics' },
          { text: 'Redis 共享缓存', link: '/zh-CN/guide/06-middleware-distributed/02-redis-cache' },
          { text: '事务提交后缓存失效', link: '/zh-CN/guide/06-middleware-distributed/03-cache-commit-invalidation' },
          { text: '可靠失效与失败恢复', link: '/zh-CN/guide/06-middleware-distributed/04-cache-invalidation-outbox' },
          { text: '消息队列基础', link: '/zh-CN/guide/06-middleware-distributed/05-message-queue-basics' },
          { text: '消费者失败恢复与消息幂等', link: '/zh-CN/guide/06-middleware-distributed/06-consumer-recovery-inbox' },
          { text: '毒消息、重试限制与死信处理', link: '/zh-CN/guide/06-middleware-distributed/07-retry-dead-letter' },
          { text: '可靠发布与 Outbox 衔接', link: '/zh-CN/guide/06-middleware-distributed/08-outbox-stream-publishing' },
          { text: '搜索基础', link: '/zh-CN/guide/06-middleware-distributed/09-search-basics' },
          { text: 'RPC 基础', link: '/zh-CN/guide/06-middleware-distributed/10-rpc-basics' },
          { text: '中间件综合实践', link: '/zh-CN/guide/06-middleware-distributed/11-middleware-basics-review' }
        ]
      },
      {
        text: 'Java 高级',
        items: [
          { text: '并发基础与线程任务', link: '/zh-CN/guide/07-java-advanced/01-concurrency-basics' },
          { text: '线程池队列与拒绝策略', link: '/zh-CN/guide/07-java-advanced/02-thread-pool-queues' },
          { text: '锁与复合状态', link: '/zh-CN/guide/07-java-advanced/03-locks-composite-state' },
          { text: '内存模型与安全发布', link: '/zh-CN/guide/07-java-advanced/04-memory-model-publication' },
          { text: 'JVM 内存与运行时诊断', link: '/zh-CN/guide/07-java-advanced/05-jvm-memory-diagnostics' },
          { text: '虚拟线程与资源限流', link: '/zh-CN/guide/07-java-advanced/06-virtual-thread-limits' },
          { text: 'Java 模块化与依赖边界', link: '/zh-CN/guide/07-java-advanced/07-java-module-boundaries' },
          { text: 'JFR 事件与性能观察', link: '/zh-CN/guide/07-java-advanced/08-jfr-task-observation' },
          { text: 'Java 高级综合复盘', link: '/zh-CN/guide/07-java-advanced/09-advanced-basics-review' }
        ]
      },
      {
        text: '微服务与云原生',
        items: [
          { text: '健康检查与就绪状态', link: '/zh-CN/guide/08-microservices-cloud-native/01-service-health-probes' },
          { text: '优雅停机与在途请求', link: '/zh-CN/guide/08-microservices-cloud-native/02-graceful-shutdown' },
          { text: '可执行 JAR 与外部化配置', link: '/zh-CN/guide/08-microservices-cloud-native/03-executable-jar-config' },
          { text: '容器镜像与非 root 运行', link: '/zh-CN/guide/08-microservices-cloud-native/04-container-nonroot' },
          { text: 'Compose 与外部 PostgreSQL', link: '/zh-CN/guide/08-microservices-cloud-native/05-compose-postgres' },
          { text: 'Flyway 与数据库版本迁移', link: '/zh-CN/guide/08-microservices-cloud-native/06-flyway-migrations' },
          { text: '构建镜像与归档交付', link: '/zh-CN/guide/08-microservices-cloud-native/07-image-delivery' },
          { text: '服务指标与低基数标签', link: '/zh-CN/guide/08-microservices-cloud-native/08-service-metrics' },
          { text: 'Prometheus 采集与查询', link: '/zh-CN/guide/08-microservices-cloud-native/09-prometheus-scraping' },
          { text: 'Prometheus 告警规则与验证', link: '/zh-CN/guide/08-microservices-cloud-native/10-prometheus-alert-rules' },
          { text: '链路追踪与上下文传播', link: '/zh-CN/guide/08-microservices-cloud-native/11-trace-context-propagation' },
          { text: '超时预算与受控重试', link: '/zh-CN/guide/08-microservices-cloud-native/12-timeout-retry-budget' },
          { text: '并发隔离与快速失败', link: '/zh-CN/guide/08-microservices-cloud-native/13-bulkhead-fail-fast' },
          { text: '熔断与半开恢复', link: '/zh-CN/guide/08-microservices-cloud-native/14-circuit-breaker-recovery' },
          { text: 'CI 分层验证与构建门禁', link: '/zh-CN/guide/08-microservices-cloud-native/15-layered-ci-gates' },
          { text: 'CI 失败证据与诊断', link: '/zh-CN/guide/08-microservices-cloud-native/16-ci-failure-evidence' },
          { text: 'Maven 依赖审计与升级验证', link: '/zh-CN/guide/08-microservices-cloud-native/17-dependency-audit' },
          { text: '蓝绿发布与回滚演练', link: '/zh-CN/guide/08-microservices-cloud-native/18-blue-green-release' },
          { text: '数据库扩展、收缩与应用回滚', link: '/zh-CN/guide/08-microservices-cloud-native/19-schema-rollout' },
          { text: '微服务与云原生综合复盘', link: '/zh-CN/guide/08-microservices-cloud-native/20-cloud-native-review' }
        ]
      },
      {
        text: '练习与项目',
        items: [
          { text: 'Java 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics/language' },
          { text: '面向对象练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics/oop' },
          { text: 'JUnit 5 专项练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation/testing' },
          { text: '数据结构基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation/structures' },
          { text: '算法入门练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation/algorithms' },
          { text: '网络基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation/network' },
          { text: '操作系统基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation/os' },
          { text: '数据库基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web/database' },
          { text: 'JDBC 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web/jdbc' },
          { text: 'HTTP 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web/http' },
          { text: 'Servlet 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web/servlet' },
          { text: 'Web 基础综合练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web/review' },
          { text: 'Spring Boot 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/boot' },
          { text: 'Spring Boot 配置练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/config' },
          { text: 'Spring Boot REST 校验练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/validation' },
          { text: 'Spring Boot 分层架构练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/layers' },
          { text: 'Spring Boot JDBC 与事务练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/transactions' },
          { text: 'Spring Boot 日志与请求追踪练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/logging' },
          { text: 'Spring Security 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/security' },
          { text: '企业级开发综合复盘练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring/review' },
          { text: '缓存基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/cache' },
          { text: 'Redis 共享缓存练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/redis' },
          { text: '消息队列基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/messaging' },
          { text: '搜索基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/search' },
          { text: 'RPC 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/rpc' },
          { text: '中间件综合实践练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware/review' },
          { text: '并发基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/concurrency' },
          { text: 'JVM 基础练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/jvm' },
          { text: 'Java 模块化练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/modules' },
          { text: 'Java 高级综合复盘练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced/review' },
          { text: '健康检查与就绪状态练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/health' },
          { text: '服务指标与可观测性练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/metrics' },
          { text: '链路追踪与上下文传播练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/tracing' },
          { text: '下游调用保护练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/resilience' },
          { text: 'CI 门禁与失败取证练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci/gates' },
          { text: 'Maven 依赖审计练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci/deps' },
          { text: '蓝绿发布练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/deploy' },
          { text: '微服务与云原生综合复盘练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/review' },
          { text: 'Compose 与 PostgreSQL 练习', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud/postgres' },
          { text: 'Spring Boot 课程管理实战', link: '/zh-CN/projects/course-manager-web' },
          { text: 'Vue 课程工作台', link: '/zh-CN/projects/course-manager-ui' },
          { text: '课程分页查询', link: '/zh-CN/projects/course-pagination' },
          { text: '主项目路线', link: '/zh-CN/projects/flagship-roadmap' }
        ]
      },
      {
        text: '参考资料',
        items: [
          { text: 'Java 手册', link: '/zh-CN/handbook/README' },
          { text: 'AI 规格工作流', link: '/zh-CN/handbook/ai-spec-workflows' },
          { text: 'RAG 工具选型', link: '/zh-CN/handbook/rag-platforms' },
          { text: 'Typora 图床配置', link: '/zh-CN/handbook/typora-image-hosting' },
          { text: '面试与复习', link: '/zh-CN/interview/README' },
          { text: '写作规范', link: '/zh-CN/writing-guide' }
        ]
      },
      { text: 'English', link: '/en/' }
    ],
    sidebar: {
      '/zh-CN/': [
        {
          text: '总览',
          items: [
            { text: '学习路线', link: '/zh-CN/roadmap/' }
          ]
        },
        {
          text: 'Java 入门',
          items: [
            {
              text: '第一个 Java 程序',
              link: '/zh-CN/guide/01-getting-started/01-first-java-program'
            },
            {
              text: '开发环境与 IntelliJ IDEA',
              link: '/zh-CN/guide/01-getting-started/02-development-environment-and-idea'
            },
            {
              text: '变量与数据类型',
              link: '/zh-CN/guide/01-getting-started/03-variables-and-data-types'
            },
            {
              text: '流程控制',
              link: '/zh-CN/guide/01-getting-started/04-control-flow'
            },
            {
              text: '方法',
              link: '/zh-CN/guide/01-getting-started/05-methods'
            },
            {
              text: '数组',
              link: '/zh-CN/guide/01-getting-started/06-arrays'
            },
            {
              text: '字符串与 StringBuilder',
              link: '/zh-CN/guide/01-getting-started/07-strings-and-stringbuilder'
            },
            {
              text: 'IntelliJ IDEA 调试',
              link: '/zh-CN/guide/01-getting-started/08-debugging-with-intellij-idea'
            }
          ]
        },
        {
          text: 'Java 核心',
          items: [
            {
              text: '类与对象',
              link: '/zh-CN/guide/02-java-core/01-classes-and-objects'
            },
            {
              text: '封装',
              link: '/zh-CN/guide/02-java-core/02-encapsulation'
            },
            {
              text: '继承与多态',
              link: '/zh-CN/guide/02-java-core/03-inheritance-and-polymorphism'
            },
            {
              text: '接口',
              link: '/zh-CN/guide/02-java-core/04-interfaces'
            },
            {
              text: '异常处理',
              link: '/zh-CN/guide/02-java-core/05-exceptions'
            },
            {
              text: '集合',
              link: '/zh-CN/guide/02-java-core/06-collections'
            },
            {
              text: '泛型',
              link: '/zh-CN/guide/02-java-core/07-generics'
            },
            {
              text: '文件 I/O',
              link: '/zh-CN/guide/02-java-core/08-file-io'
            },
            {
              text: '日期与时间 API',
              link: '/zh-CN/guide/02-java-core/09-date-time-api'
            },
            {
              text: 'Lambda 与 Stream API',
              link: '/zh-CN/guide/02-java-core/10-lambda-streams'
            },
            {
              text: '枚举与常用标准库',
              link: '/zh-CN/guide/02-java-core/11-enums-standard-library'
            },
            {
              text: 'Java 核心综合复盘',
              link: '/zh-CN/guide/02-java-core/12-java-core-review'
            }
          ]
        },
        {
          text: '工程基础',
          items: [
            {
              text: '测试、Maven 与工程化验证',
              link: '/zh-CN/guide/03-engineering-foundation/01-testing-maven-ci'
            },
            {
              text: 'JUnit 5 专项练习',
              link: '/zh-CN/guide/03-engineering-foundation/02-junit5-testing-basics'
            },
            {
              text: '数据结构基础',
              link: '/zh-CN/guide/03-engineering-foundation/03-data-structures-basics'
            },
            {
              text: '算法入门',
              link: '/zh-CN/guide/03-engineering-foundation/04-algorithms-basics'
            },
            {
              text: '网络基础',
              link: '/zh-CN/guide/03-engineering-foundation/05-network-basics'
            },
            {
              text: '操作系统基础',
              link: '/zh-CN/guide/03-engineering-foundation/06-operating-system-basics'
            }
          ]
        },
        {
          text: '数据库与 Web',
          items: [
            {
              text: '数据库基础',
              link: '/zh-CN/guide/04-database-web/01-database-basics'
            },
            {
              text: 'JDBC 基础',
              link: '/zh-CN/guide/04-database-web/02-jdbc-basics'
            },
            {
              text: 'HTTP 基础',
              link: '/zh-CN/guide/04-database-web/03-http-basics'
            },
            {
              text: 'Servlet 基础',
              link: '/zh-CN/guide/04-database-web/04-servlet-basics'
            },
            {
              text: 'Web 基础综合复盘',
              link: '/zh-CN/guide/04-database-web/05-web-basics-review'
            }
          ]
        },
        {
          text: '企业级开发',
          items: [
            {
              text: 'Spring Boot 基础',
              link: '/zh-CN/guide/05-enterprise-development/01-spring-boot-basics'
            },
            {
              text: 'Spring Boot 配置',
              link: '/zh-CN/guide/05-enterprise-development/02-spring-boot-configuration'
            },
            {
              text: 'Spring Boot REST 校验',
              link: '/zh-CN/guide/05-enterprise-development/03-spring-boot-rest-validation'
            },
            {
              text: 'Spring Boot 分层架构',
              link: '/zh-CN/guide/05-enterprise-development/04-spring-boot-layered-architecture'
            },
            {
              text: 'Spring Boot JDBC 与事务',
              link: '/zh-CN/guide/05-enterprise-development/05-spring-boot-jdbc-transactions'
            },
            {
              text: 'Spring Boot 日志与请求追踪',
              link: '/zh-CN/guide/05-enterprise-development/06-spring-boot-logging'
            },
            {
              text: 'Spring Security 基础',
              link: '/zh-CN/guide/05-enterprise-development/07-spring-boot-security'
            },
            {
              text: '企业级开发综合复盘',
              link: '/zh-CN/guide/05-enterprise-development/08-enterprise-basics-review'
            }
          ]
        },
        {
          text: '中间件与分布式',
          items: [
            { text: '缓存基础', link: '/zh-CN/guide/06-middleware-distributed/01-cache-basics' },
            { text: 'Redis 共享缓存', link: '/zh-CN/guide/06-middleware-distributed/02-redis-cache' },
            { text: '事务提交后缓存失效', link: '/zh-CN/guide/06-middleware-distributed/03-cache-commit-invalidation' },
            { text: '可靠失效与失败恢复', link: '/zh-CN/guide/06-middleware-distributed/04-cache-invalidation-outbox' },
            { text: '消息队列基础', link: '/zh-CN/guide/06-middleware-distributed/05-message-queue-basics' },
            { text: '消费者失败恢复与消息幂等', link: '/zh-CN/guide/06-middleware-distributed/06-consumer-recovery-inbox' },
            { text: '毒消息、重试限制与死信处理', link: '/zh-CN/guide/06-middleware-distributed/07-retry-dead-letter' },
            { text: '可靠发布与 Outbox 衔接', link: '/zh-CN/guide/06-middleware-distributed/08-outbox-stream-publishing' },
            { text: '搜索基础', link: '/zh-CN/guide/06-middleware-distributed/09-search-basics' },
            { text: 'RPC 基础', link: '/zh-CN/guide/06-middleware-distributed/10-rpc-basics' },
            { text: '中间件综合实践', link: '/zh-CN/guide/06-middleware-distributed/11-middleware-basics-review' }
          ]
        },
        {
          text: 'Java 高级',
          items: [
            { text: '并发基础与线程任务', link: '/zh-CN/guide/07-java-advanced/01-concurrency-basics' },
            { text: '线程池队列与拒绝策略', link: '/zh-CN/guide/07-java-advanced/02-thread-pool-queues' },
            { text: '锁与复合状态', link: '/zh-CN/guide/07-java-advanced/03-locks-composite-state' },
            { text: '内存模型与安全发布', link: '/zh-CN/guide/07-java-advanced/04-memory-model-publication' },
            { text: 'JVM 内存与运行时诊断', link: '/zh-CN/guide/07-java-advanced/05-jvm-memory-diagnostics' },
            { text: '虚拟线程与资源限流', link: '/zh-CN/guide/07-java-advanced/06-virtual-thread-limits' },
            { text: 'Java 模块化与依赖边界', link: '/zh-CN/guide/07-java-advanced/07-java-module-boundaries' },
            { text: 'JFR 事件与性能观察', link: '/zh-CN/guide/07-java-advanced/08-jfr-task-observation' },
            { text: 'Java 高级综合复盘', link: '/zh-CN/guide/07-java-advanced/09-advanced-basics-review' }
          ]
        },
        {
          text: '微服务与云原生',
          items: [
            { text: '健康检查与就绪状态', link: '/zh-CN/guide/08-microservices-cloud-native/01-service-health-probes' },
            { text: '优雅停机与在途请求', link: '/zh-CN/guide/08-microservices-cloud-native/02-graceful-shutdown' },
            { text: '可执行 JAR 与外部化配置', link: '/zh-CN/guide/08-microservices-cloud-native/03-executable-jar-config' },
            { text: '容器镜像与非 root 运行', link: '/zh-CN/guide/08-microservices-cloud-native/04-container-nonroot' },
            { text: 'Compose 与外部 PostgreSQL', link: '/zh-CN/guide/08-microservices-cloud-native/05-compose-postgres' },
            { text: 'Flyway 与数据库版本迁移', link: '/zh-CN/guide/08-microservices-cloud-native/06-flyway-migrations' },
            { text: '构建镜像与归档交付', link: '/zh-CN/guide/08-microservices-cloud-native/07-image-delivery' },
            { text: '服务指标与低基数标签', link: '/zh-CN/guide/08-microservices-cloud-native/08-service-metrics' },
            { text: 'Prometheus 采集与查询', link: '/zh-CN/guide/08-microservices-cloud-native/09-prometheus-scraping' },
            { text: 'Prometheus 告警规则与验证', link: '/zh-CN/guide/08-microservices-cloud-native/10-prometheus-alert-rules' },
            { text: '链路追踪与上下文传播', link: '/zh-CN/guide/08-microservices-cloud-native/11-trace-context-propagation' },
            { text: '超时预算与受控重试', link: '/zh-CN/guide/08-microservices-cloud-native/12-timeout-retry-budget' },
            { text: '并发隔离与快速失败', link: '/zh-CN/guide/08-microservices-cloud-native/13-bulkhead-fail-fast' },
            { text: '熔断与半开恢复', link: '/zh-CN/guide/08-microservices-cloud-native/14-circuit-breaker-recovery' },
            { text: 'CI 分层验证与构建门禁', link: '/zh-CN/guide/08-microservices-cloud-native/15-layered-ci-gates' },
            { text: 'CI 失败证据与诊断', link: '/zh-CN/guide/08-microservices-cloud-native/16-ci-failure-evidence' },
            { text: 'Maven 依赖审计与升级验证', link: '/zh-CN/guide/08-microservices-cloud-native/17-dependency-audit' },
            { text: '蓝绿发布与回滚演练', link: '/zh-CN/guide/08-microservices-cloud-native/18-blue-green-release' },
            { text: '数据库扩展、收缩与应用回滚', link: '/zh-CN/guide/08-microservices-cloud-native/19-schema-rollout' },
            { text: '微服务与云原生综合复盘', link: '/zh-CN/guide/08-microservices-cloud-native/20-cloud-native-review' }
          ]
        },
        {
          text: '项目与练习',
          items: [
            { text: '主项目路线', link: '/zh-CN/projects/flagship-roadmap' },
            { text: 'Spring Boot 课程管理实战', link: '/zh-CN/projects/course-manager-web' },
            { text: 'Vue 课程工作台', link: '/zh-CN/projects/course-manager-ui' },
            { text: '课程分页查询', link: '/zh-CN/projects/course-pagination' }
          ]
        },
        {
          text: '参考资料',
          items: [
            { text: 'Java 手册', link: '/zh-CN/handbook/README' },
            { text: 'AI 规格工作流', link: '/zh-CN/handbook/ai-spec-workflows' },
            { text: 'RAG 工具选型', link: '/zh-CN/handbook/rag-platforms' },
            { text: 'Typora 图床配置', link: '/zh-CN/handbook/typora-image-hosting' },
            { text: '面试与复习', link: '/zh-CN/interview/README' },
            { text: '写作规范', link: '/zh-CN/writing-guide' }
          ]
        }
      ]
    }
  }
})
