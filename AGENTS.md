# AGENTS.md — WeBlog 博客系统

## Project Overview

WeBlog 是一个前后端分离的个人博客系统，集成了 AI 智能问答（Spring AI 1.1.8 + DeepSeek + Tool Calling Agent）、运维监控告警、文件上传、仪表盘统计等功能。

## 开发与测试协作

本仓库使用 AgentTeams 团队 `weblog-core-team-v2` 协作开发：主会话担任 team-leader（技术领队/项目负责人），另有 `backend-engineer-v2`（后端工程师）、`frontend-engineer-v2`（UI 前端工程师）与 `test-engineer-v2`（测试工程师，负责整个项目的测试）三名成员；团队状态位于 `.agent-teams/weblog-core-team-v2/`，启用或重建需用户按 `/agent-teams` 计划审批确认。

1. team-leader 负责需求澄清、拟定简短方案、明确数据结构/接口契约与验收条件，并将待决事项和方案提交给用户确认后再进入实现。
2. 契约确定后按职责分派任务：`backend-engineer-v2` 负责后端五模块、数据库与接口实现；`frontend-engineer-v2` 负责 Vue 3 + Naive UI 页面、组件与 API 对接；`test-engineer-v2` 负责全项目测试计划、自动化测试、接口与页面回归、SEO 预渲染验证、缺陷复验与发布验收。成员完成任务后自查并回传验收条件、改动文件、运行条件与检查结果。
3. team-leader 协调前后端联调与测试交付，依据 `test-engineer-v2` 的独立测试证据安排对应成员修复已确认范围内的缺陷并复验。交付结论以全部约定验收通过为准；存在失败或必需测试阻塞时，向用户说明影响、证据和需要满足的前置条件。

## Tech Stack

### Backend

- **框架**: Spring Boot 3.5.9 + Java 17
- **ORM**: MyBatis-Plus 3.5.10.1（逻辑删除、分页、驼峰映射）
- **安全**: Spring Security + JWT (jjwt 0.12.5) + Redis 白名单
- **数据库**: MySQL 8.0（Druid 1.2.27 或 HikariCP）
- **缓存**: Spring Data Redis（Lettuce 连接池）
- **文档**: SpringDoc OpenAPI 2.8.9（/swagger-ui.html）
- **对象存储**: Aliyun OSS SDK 3.18.0
- **AI**: Spring AI 1.1.8 + DeepSeek（`spring-ai-starter-model-deepseek` + `ChatClient` + `@Tool` Tool Calling Agent）

### Frontend

- **框架**: Vue 3.2.47 + Vite 4.1.4 + Vue Router 4 + Vuex 4
- **UI 库**: Element Plus 2.3.3（后台管理）+ Flowbite 1.7.0（前台组件）
- **CSS**: WindiCSS 3.5.6（vite-plugin-windicss 按需加载）+ TailwindCSS 3.3.2
- **HTTP**: Axios 1.3.5（请求拦截器自动注入 Token，响应拦截器处理 401/403）
- **图表**: ECharts 5.4.2（仪表盘统计）
- **编辑器**: mavon-editor / md-editor-v3 / editor.md
- **动画**: GSAP 3.11.5 / animate.css 4.1.1
- **代码高亮**: highlight.js 11.8（tokyo-night-dark 主题）
- **图片预览**: v-viewer + viewerjs 3.0.11
- **工具**: @vueuse/core 10.0.2（useCookies 管理 Token）

## Ports

- **后端**: 8081
- **前端**: 6066（Vite 代理 `/api` → `http://localhost:8081`，自动剥掉 `/api` 前缀）

## Project Structure

```
WeBlog/
├── pom.xml                          # 聚合 POM（Spring Boot 3.5.9）
├── sql/weblog.sql                   # 数据库 DDL（15 张表）
│
├── weblog-common/                   # 公共模块（配置+工具+安全）
│   └── src/main/java/com/blog/
│       ├── config/                  # SecurityConfig, CorsConfig, RedisConfig, AsyncConfig, OpenApiConfig
│       ├── exception/               # BusinessException + GlobalExceptionHandler (@RestControllerAdvice)
│       ├── filter/                  # JwtAuthenticationFilter (OncePerRequestFilter)
│       ├── result/                  # Result<T> {success,message,data} + PageResult<T>
│       └── utils/                   # JwtUtil, AliyunOSSOperator, IpUtil, RedisConstants, RateLimiter, MailNotifier, DingTalkNotifier
│
├── weblog-pojo/                     # 数据模型（25 DTO + 15 Entity + 15 VO）
│
├── weblog-monitor/                  # 监控告警模块
│   ├── aspect/                      # @Aspect 拦截 Controller + 外部 API 请求
│   ├── controller/                  # MonitorController（日志/告警规则/告警记录 CRUD）
│   ├── service/                     # MonitorLogService + AlertService（定时扫描规则）
│   └── LogEvent/LogEventListener    # 事件驱动：AOP → 发布事件 → 异步持久化日志
│
├── weblog-ai/                       # AI 智能问答模块（Spring AI + DeepSeek + Tool Calling）
│   ├── config/                      # AiConfig（MapperScan + AiProperties）
│   ├── controller/                  # ChatController（/ai/chat/stream/text, /ai/session/*）
│   ├── tool/                        # BlogDataProvider, BlogTools（@Tool）, SourceCollector
│   ├── service/                     # ChatService（ChatClient 流式 + ToolCallAdvisor）
│   │                                # ChatMemoryService（ai_chat_memory 会话历史+过期）
│   └── mapper/                      # AiChatMemoryMapper
│
├── weblog-server/                   # 主启动模块（聚合所有子模块）
│   ├── controller/admin/            # 7 个管理员接口（文章/分类/标签/用户/仪表盘/博客设置）
│   ├── controller/frontend/         # 6 个前台接口（文章/分类/标签/归档/索引/博客设置）
│   ├── mapper/                      # 11 个 MyBatis-Plus Mapper
│   ├── service/                     # 14 个 Service 接口+实现
│   ├── listener/                    # BlogDataProviderImpl（为 AI @Tool 提供真实业务数据）, ArticleSeoChangeListener
│   └── resources/                   # application.yaml + application-{local,druid,example}.yaml
│
└── weblog-vue3/                     # Vue 3 前端
    ├── vite.config.js               # Vite 配置（proxy, WindiCSS, Element Plus auto-import）
    ├── tailwind.config.js           # TailwindCSS 配置（Flowbite 插件）
    └── src/
        ├── main.js                  # 入口（注册 Element Plus 图标/highlight.js/v-viewer）
        ├── App.vue                  # 根组件（el-config-provider + 路由过渡动画）
        ├── axios.js                 # Axios 实例（Token 注入 + 401/403 拦截 + 7s 超时）
        ├── permission.js            # 路由鉴权守卫（beforeEach: Token 校验 + 加载博客设置）
        ├── router/index.js          # 17 条路由（前台 9 + 后台 8 + 404）
        ├── store/index.js           # Vuex（user + setting + menuWidth）
        ├── composables/             # auth.js（Cookie Token 管理）+ util.js（UI 工具封装）
        ├── api/
        │   ├── admin/               # 7 个后台 API 模块
        │   └── frontend/            # 8 个前台 API 模块（含 chat.js SSE 流式）
        ├── pages/
        │   ├── admin/               # 9 个后台页面（仪表盘/文章/分类/标签/设置/监控日志/告警）
        │   └── frontend/            # 前台页面（首页/文章详情/归档/搜索/AI 聊天等）
        ├── layouts/                 # 公共 PublicLayout.vue、后台 admin.vue 与共享组件
        └── components/              # 骨架屏/图表/花瓣动画/MDEditor/FormDrawer 等

```

## Database Tables（15 tables）

| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| article | 文章表 | id, title, title_image, description, create_time, update_time, is_deleted, read_num |
| article_content | 文章内容表 | id, article_id, content (TEXT) |
| article_category_rel | 文章-分类关联表 | id, article_id, category_id |
| article_tag_rel | 文章-标签关联表 | id, article_id, tag_id |
| category | 分类表 | id, name (UNIQUE), is_deleted |
| tag | 标签表 | id, name (UNIQUE), is_deleted |
| user | 用户表 | id, username, avatar, password (BCrypt), is_deleted |
| user_role | 用户角色表 | id, username, role (ROLE_ADMIN / ROLE_VISITOR) |
| blog_setting | 博客设置 | id, blog_name, author, avatar, social links |
| statistics_article_pv | PV 统计 | id, pv_date (UNIQUE), pv_count |
| visitor_record | 访客记录 | id, visitor, ip_address, ip_region, visit_time |
| monitor_log | 监控日志 | id, service_name, level, type, method, uri, http_method, duration, error_message, ip |
| monitor_alert_rule | 告警规则 | id, name, log_level, time_window, threshold, status |
| monitor_alert_record | 告警记录 | id, rule_id, log_level, trigger_count, threshold, notify_status |
| ai_chat_memory | AI 聊天记录 | id, session_id, user_message, ai_message, sources (JSON), create_time |

All business tables: `is_deleted` logical delete, `create_time`/`update_time` auto-fill, `AUTO_INCREMENT` primary key.

## Build & Run Commands

### Backend

```bash
# Full build
mvn clean install -DskipTags

# Run dev
mvn spring-boot:run -pl weblog-server -DskipTests

# Run with debug security logging
mvn spring-boot:run -pl weblog-server -DskipTests \
  -Dspring-boot.run.jvmArguments="-Dlogging.level.org.springframework.security=DEBUG"
```

### Frontend

```bash
cd weblog-vue3
npm install
npm run dev       # → http://localhost:6066
npm run build     # → dist/
```

## Architecture Patterns

### Authentication Flow

1. Login: username+password → `AuthenticationManager` → JWT signed → stored in Redis whitelist → returned as Bearer token
2. Request: `JwtAuthenticationFilter` extracts Bearer token → parses JWT (`JwtUtil`) → checks Redis whitelist → sets `SecurityContextHolder`
3. Stateless session (`SessionCreationPolicy.STATELESS`), roles: `ROLE_ADMIN` / `ROLE_VISITOR`
4. Token stored in Cookie on frontend via `@vueuse/integrations/useCookies`
5. Axios request interceptor automatically attaches `Authorization: Bearer <token>` header
6. Axios response interceptor: 401 → auto-logout; 403 (empty body) → treat as expired; 403 (JSON) → show permission denied

### Unified Response

- `Result<T>`: `{success, message, data}`
- `PageResult<T>`: `{records, total, current, size, pages}`
- All controllers return `Result<T>` directly
- `GlobalExceptionHandler` handles: `DuplicateKeyException`, `MethodArgumentNotValidException`, `AccessDeniedException`, `BusinessException`

### AI Chat (Spring AI + DeepSeek + Tool Calling)

1. **Model**: 父 POM 引入 `spring-ai-bom 1.1.8`，`weblog-ai` 引入 `spring-ai-starter-model-deepseek`，统一使用 `spring.ai.deepseek.*` 配置（默认 `deepseek-chat` 非思考模式，避免 `<think>` 标签泄漏）
2. **Tools**: `BlogTools` 提供 `searchArticles` / `getArticleDetail` / `listCategories` / `listTags` / `getBlogSetting` 五个 `@Tool`，由 `weblog-server` 的 `BlogDataProviderImpl` 直查真实业务库；`ToolCallAdvisor` 在流式对话中执行工具调用闭环
3. **Chat**: 用户问题 + `ai_chat_memory` 历史 → `ChatClient.stream().content()` 流式返回 DeepSeek 回答；工具命中的文章通过 `ToolContext` 中的 `SourceCollector` 实时收集为真实 `sources`
4. **Session**: 24h（21600s）过期在 `ChatMemoryServiceImpl.getRecentChats()`；`sessionId` 由后端生成并随末尾元数据返回，前端 `localStorage('ai_session_id')` 保持不变
5. **流式契约**: `POST /ai/chat/stream/text` 返回 `StreamingResponseBody` 纯文本流，末尾追加 `___META___` JSON（`{sessionId,sources}`），前端零改动
6. **文章变更**: `ArticleChangeEvent` 放在 `weblog-common`；`ArticleSeoChangeListener`（AFTER_COMMIT）只发布 `SeoRebuildRequestedEvent`，由 `SeoRebuildService` 防抖后重建预渲染页面；AI 无需向量索引

### Surveillance (AOP Monitoring)

- `ControllerMonitorAspect`: intercepts all `com.blog.controller..*` methods, records URI/method/duration/IP
- Slow requests (>3s) log WARN + publish `LogEvent`
- `LogEventListener` persists to `monitor_log` asynchronously
- `AlertService` scans `monitor_alert_rule` periodically, triggers alert when log count exceeds threshold within time window

### Event-Driven Cross-Module Decoupling

- `ApplicationEventPublisher` + `@TransactionalEventListener(AFTER_COMMIT)` pattern
- `ArticleChangeEvent` → `ArticleSeoChangeListener` (server module publishes `SeoRebuildRequestedEvent` → SEO 重建)
- `LogEvent` → `LogEventListener` (monitor module persists request log)

## API Security Pattern

- **Public**: `/ai/chat/stream/text`, `/ai/session/**`, `/article/**`, `/category/**`, `/tag/**`, `/archive/**`, `/blog/**`, `/index/**` — no auth required
- **Admin**: all other endpoints require JWT authentication + `@PreAuthorize("hasRole('ADMIN')")`
- **Swagger**: public (`/swagger-ui/**`, `/v3/api-docs/**`)

## Frontend Routing (17 routes)

- Frontend pages: `/` (home), `/article/detail`, `/category`, `/tag`, `/category/list`, `/tag/list`, `/archive`, `/search`, `/ai` (chat)
- Admin pages: `/admin` (dashboard), `/admin/article/list`, `/admin/category/list`, `/admin/tag/list`, `/admin/blog/setting`, `/admin/monitor/log`, `/admin/monitor/rule`, `/admin/monitor/alert`

## Key Frontend Conventions

- **All pages** use `<script setup>` Composition API
- **Public blog pages** use `layouts/PublicLayout.vue` for the shared header, footer and public theme tokens
- **Admin pages** use `layouts/admin.vue` (sidebar + header + tag tabs + content area)
- **API layer**: one file per domain, `axios.post()` for all requests
- **Dark mode**: `localStorage('theme')` + `document.documentElement.classList.toggle('dark')`
