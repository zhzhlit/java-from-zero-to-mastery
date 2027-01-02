import { defineConfig } from 'vitepress'
import { fileURLToPath } from 'node:url'

const vuePackages = new Set(['vue', 'vue/server-renderer'])

const basics = [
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
  }
]

const development = [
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
  }
]

const advanced = [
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
    text: '扩展方向',
    items: [
      { text: '命令行工具：检查 JAR 清单', link: '/zh-CN/guide/09-extensions/01-jar-inspector' },
      { text: '检查类文件版本与多版本 JAR', link: '/zh-CN/guide/09-extensions/02-jar-release' },
      { text: '检查 Spring Boot 内嵌依赖', link: '/zh-CN/guide/09-extensions/03-boot-libraries' },
      { text: '命令行工具交付验收', link: '/zh-CN/guide/09-extensions/04-jar-cli-review' },
      { text: '查找并运行 Maven 练习模块', link: '/zh-CN/guide/09-extensions/38-reactor-lookup' },
      { text: '配对查找 starter 与 solution', link: '/zh-CN/guide/09-extensions/39-reactor-pairs' },
      { text: '交付可执行的模块查询工具', link: '/zh-CN/guide/09-extensions/40-reactor-delivery' },
      { text: '导出练习配对清单', link: '/zh-CN/guide/09-extensions/41-reactor-inventory' },
      { text: '检查练习目录完整性', link: '/zh-CN/guide/09-extensions/42-reactor-pair-audit' },
      { text: '发现未登记的练习', link: '/zh-CN/guide/09-extensions/43-reactor-unlisted-exercises' },
      { text: '学习事件导入与坏行隔离', link: '/zh-CN/guide/09-extensions/05-event-ingestion' },
      { text: '事件去重与学习日报', link: '/zh-CN/guide/09-extensions/06-daily-learning' },
      { text: '学习日报的原子发布', link: '/zh-CN/guide/09-extensions/07-report-publication' },
      { text: '迟到事件与多文件重算', link: '/zh-CN/guide/09-extensions/08-batch-replay' },
      { text: '批次清单与数据质量校验', link: '/zh-CN/guide/09-extensions/09-batch-manifest' },
      { text: '学习日报逐项对账', link: '/zh-CN/guide/09-extensions/10-report-reconciliation' },
      { text: '数据工程综合验收', link: '/zh-CN/guide/09-extensions/11-data-review' },
      { text: '课程报名的端口与适配器', link: '/zh-CN/guide/09-extensions/12-enrollment-ports' },
      { text: 'JDBC 名单适配器与事务回滚', link: '/zh-CN/guide/09-extensions/13-jdbc-roster' },
      { text: '报名存储契约与并发验证', link: '/zh-CN/guide/09-extensions/14-store-contract' },
      { text: '报名冲突与有限重试', link: '/zh-CN/guide/09-extensions/15-enrollment-retry' },
      { text: '报名架构综合验收', link: '/zh-CN/guide/09-extensions/16-enrollment-review' },
      { text: 'Android 课程列表的页面状态', link: '/zh-CN/guide/09-extensions/17-android-state' },
      { text: 'Android 后台加载与界面回调', link: '/zh-CN/guide/09-extensions/18-android-loader' },
      { text: 'Android 页面重建与状态绑定', link: '/zh-CN/guide/09-extensions/19-android-binding' },
      { text: 'Android 刷新取消与状态回退', link: '/zh-CN/guide/09-extensions/20-android-cancel' },
      { text: 'Android 课程列表综合验收', link: '/zh-CN/guide/09-extensions/21-android-review' },
      { text: '开源协作：最小复现与回归验证', link: '/zh-CN/guide/09-extensions/22-contribution-repro' },
      { text: '开源协作：公共 API 兼容性', link: '/zh-CN/guide/09-extensions/23-contribution-compatibility' },
      { text: '开源协作：自动验证二进制兼容性', link: '/zh-CN/guide/09-extensions/24-contribution-binary-check' },
      { text: '开源协作：用发布 JAR 验证旧客户端', link: '/zh-CN/guide/09-extensions/25-contribution-jar-check' },
      { text: '开源协作：发布验收与失败证据', link: '/zh-CN/guide/09-extensions/26-contribution-review' },
      { text: '结业项目：课程目录导入预检', link: '/zh-CN/guide/09-extensions/27-capstone-catalog' },
      { text: '结业项目：原子发布课程目录', link: '/zh-CN/guide/09-extensions/28-capstone-publish' },
      { text: '结业项目：可执行目录发布命令', link: '/zh-CN/guide/09-extensions/29-capstone-cli' },
      { text: '结业项目：可执行 JAR 端到端验收', link: '/zh-CN/guide/09-extensions/30-capstone-acceptance' },
      { text: '结业项目：只读目录预检命令', link: '/zh-CN/guide/09-extensions/31-capstone-check' },
      { text: '结业项目：目录发布回退演练', link: '/zh-CN/guide/09-extensions/32-capstone-recovery' },
      { text: '结业项目：独立验收交付 JAR', link: '/zh-CN/guide/09-extensions/33-capstone-delivery' },
      { text: '结业项目：发布中的并发读验收', link: '/zh-CN/guide/09-extensions/34-capstone-visibility' },
      { text: '结业项目：比较两版课程目录', link: '/zh-CN/guide/09-extensions/35-capstone-diff' },
      { text: '结业项目：UTF-8 输入兼容', link: '/zh-CN/guide/09-extensions/36-capstone-encoding' },
      { text: '结业项目：综合交付验收', link: '/zh-CN/guide/09-extensions/37-capstone-review' }
    ]
  }
]

const projects = {
  text: '主项目',
  items: [
    { text: '主项目路线', link: '/zh-CN/projects/flagship-roadmap' },
    { text: 'Spring Boot 课程管理实战', link: '/zh-CN/projects/course-manager-web' },
    { text: 'Vue 课程工作台', link: '/zh-CN/projects/course-manager-ui' },
    { text: '课程分页查询', link: '/zh-CN/projects/course-pagination' },
    { text: '登录与个人进度', link: '/zh-CN/projects/learner-sessions' },
    { text: '跨域会话与预检', link: '/zh-CN/projects/course-cors' },
    { text: 'Redis 课程详情缓存', link: '/zh-CN/projects/course-detail-cache' },
    { text: '课程搜索与排序', link: '/zh-CN/projects/course-search' },
    { text: '异步学习统计', link: '/zh-CN/projects/progress-stats' },
    { text: '工作台统计刷新', link: '/zh-CN/projects/stats-ui' },
    { text: '异步结课通知', link: '/zh-CN/projects/completion-notices' },
    { text: '工作台结课通知', link: '/zh-CN/projects/notices-ui' },
    { text: '失败统计任务重试', link: '/zh-CN/projects/stats-retry' },
    { text: '工作台统计重试', link: '/zh-CN/projects/retry-ui' },
    { text: 'Redis Streams 统计消费', link: '/zh-CN/projects/stats-stream' },
    { text: '课程搜索压测基线', link: '/zh-CN/projects/catalog-baseline' },
    { text: 'Lucene 索引排序与性能对比', link: '/zh-CN/projects/search-sort' },
    { text: '课程详情缓存击穿保护', link: '/zh-CN/projects/cache-singleflight' },
    { text: '拆出只读课程目录服务', link: '/zh-CN/projects/catalog-service' },
    { text: '课程详情的条件 GET', link: '/zh-CN/projects/catalog-conditional-get' },
    { text: '目录客户端重新验证', link: '/zh-CN/projects/catalog-revalidation' },
    { text: '目录条件请求的响应契约', link: '/zh-CN/projects/catalog-validator-contract' },
    { text: '网关转发公开目录条件请求', link: '/zh-CN/projects/gateway-conditional-get' },
    { text: '目录响应正文的传输基线', link: '/zh-CN/projects/catalog-transfer-baseline' },
    { text: '预生成目录响应快照', link: '/zh-CN/projects/catalog-response-snapshots' },
    { text: '启动时加载外部目录快照', link: '/zh-CN/projects/catalog-external-snapshot' },
    { text: '目录换版与回退联调', link: '/zh-CN/projects/catalog-snapshot-rollover' },
    { text: '离线预检目录快照', link: '/zh-CN/projects/catalog-offline-check' },
    { text: '目录换版兼容审查', link: '/zh-CN/projects/catalog-upgrade-check' },
    { text: '目录发布前门禁演练', link: '/zh-CN/projects/catalog-release-gate' },
    { text: '目录调用超时、重试与降级', link: '/zh-CN/projects/catalog-resilience' },
    { text: '网关路由与统一入口', link: '/zh-CN/projects/course-gateway' },
    { text: '微服务拆分复盘', link: '/zh-CN/projects/service-review' },
    { text: '目录服务容器化与健康探针', link: '/zh-CN/projects/catalog-image' },
    { text: '三服务 Compose 编排', link: '/zh-CN/projects/course-compose' },
    { text: '本地 Kubernetes 部署与配置', link: '/zh-CN/projects/course-kubernetes' },
    { text: '集群部署验收与证据', link: '/zh-CN/projects/kind-review' },
    { text: '课程原文检索与引用', link: '/zh-CN/projects/lesson-retrieval' },
    { text: '工作台学习助手与引用跳转', link: '/zh-CN/projects/lesson-assistant' },
    { text: '课程检索评估', link: '/zh-CN/projects/lesson-evaluation' },
    { text: '课程向量检索与拒答', link: '/zh-CN/projects/lesson-vectors' },
    { text: '基于讲义的本地模型讲解', link: '/zh-CN/projects/lesson-rag' },
    { text: '工作台讲解与原文核对', link: '/zh-CN/projects/assistant-explanations' },
    { text: '学习助手复核记录与统计', link: '/zh-CN/projects/assistant-review' }
  ]
}

const references = {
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

export default defineConfig({
  title: 'Java 从零到精通',
  description: '以 Java 21 为基线的系统化 Java 学习项目',
  base: (process.env.PAGES_BASE_PATH || '').replace(/\/+$/, '') + '/',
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
      { text: '基础', items: basics },
      { text: '后端', items: development },
      { text: '进阶', items: advanced },
      {
        text: '练习',
        items: [
          { text: '全部练习与验证命令', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises' },
          { text: 'Java 基础与核心', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/basics' },
          { text: '工程基础', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/foundation' },
          { text: '数据库与 Web', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/web' },
          { text: '企业级开发', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/spring' },
          { text: '中间件与分布式', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/middleware' },
          { text: 'Java 高级', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/advanced' },
          { text: '微服务与云原生', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/cloud' },
          { text: '扩展方向', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/extensions' },
          { text: 'CI 工程', link: 'https://github.com/zhzhlit/java-from-zero-to-mastery/tree/main/exercises/ci' }
        ]
      },
      projects,
      references,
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
        ...[...basics, ...development, ...advanced, projects, references].map(group => ({
          ...group,
          collapsed: true
        }))
      ]
    }
  }
})
