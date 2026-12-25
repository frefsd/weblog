<div align="center">

# 🧊 WeBlog — 给博客装上 AI 大脑

**一个人从零开发的全栈博客系统：自研 RAG 智能问答 + AOP 运维监控告警 + JWT 安全认证**

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.9-brightgreen)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-orange)](https://www.java.com/)
[![Vue](https://img.shields.io/badge/Vue-3.2-42b883)](https://vuejs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)](https://www.mysql.com/)
[![PRs Welcome](https://img.shields.io/badge/PRs-Welcome-pink)](https://github.com/frefsd/weblog)

</div>

---

## ✨ 为什么值得一看

| | 亮点 | 说明 |
|---|---|---|
| 🤖 | **自研 RAG，零外部向量库** | 不依赖 Milvus / ES / Pinecone，自实现 Embedding 存储 + 余弦相似度检索，JSON 文件持久化，轻量可跑 |
| ⚡ | **SSE 流式 AI 对话** | 逐 token 输出 + 引用来源跳转 + 24h 会话管理 + 随时中断，体验接近 ChatGPT |
| 🔔 | **AOP 全链路监控告警** | 零侵入切面采集所有请求，慢请求标记 + 时间窗口阈值触发 + 邮件通知，业务代码零改动 |
| 🔐 | **JWT + Redis 白名单** | 解决 JWT 无法主动失效的痛点——退出登录/改密即时生效 |
| 🧩 | **6 模块事件驱动架构** | 文章发布自动触发 AI 索引更新，模块间零硬编码依赖 |
| 🎨 | **前后端双 UI 体系** | 前台 Flowbite + TailwindCSS，后台 Element Plus + ECharts 仪表盘 |

> 💡 前端界面设计参考了开源项目 [WeBlog](https://gitee.com/AllenJiang/WeBlog)，后端架构、数据库设计与业务逻辑完全独立开发。

---

## 🚀 在线体验

**访客账号**（免注册，直接登录）：

| 用户名 | 密码 |
|--------|------|
| `vistor` | `vistor` |

> 🌐 在线体验：**[https://www.fanchen.tech](https://www.fanchen.tech)**（已部署上线）

---

## 📸 界面预览

界面效果演示请观看 B 站视频：[BV1WPu56uEWk](https://www.bilibili.com/video/BV1WPu56uEWk)，或直接访问在线体验地址。

---

## 🛠 技术栈

**后端**：Spring Boot 3.5.9 · Java 17 · MyBatis-Plus 3.5.10 · Spring Security 6 · jjwt 0.12.5 · MySQL 8.0 · Redis (Lettuce) · Aliyun OSS · SpringDoc OpenAPI · Spring AI 1.1.8 + DeepSeek（ChatClient + Tool Calling Agent）

**前端**：Vue 3.2 (Composition API) · Vite 4.1 · Vue Router 4 · Vuex 4 · Element Plus · TailwindCSS · WindiCSS · ECharts 5.4 · mavon-editor / md-editor-v3 · Axios · GSAP

**AI**：DeepSeek Tool Calling Agent · `@Tool` 实时查询博客数据 · `ChatClient` 流式对话 · `ai_chat_memory` 会话持久化 · 事件驱动 SEO 自动重建

---

## 🏗 系统架构

```text
┌──────────────────────────────────────────────────────────────┐
│                        前端 (Vue 3)                           │
│               weblog-vue3/ · Vite · 端口 6066                 │
│         API 封装 / 路由鉴权守卫 / Vuex / 双 UI 体系           │
└──────────────────────────┬───────────────────────────────────┘
                           │ HTTP + SSE（/api 代理 → 8081）
                           ▼
┌──────────────────────────────────────────────────────────────┐
│                    后端 (Spring Boot 3.5.9)                   │
├───────────┬───────────┬──────────────┬──────────────────────┤
│ weblog-   │ weblog-   │ weblog-      │ weblog-ai            │
│ common    │ pojo      │ monitor      │ (Spring AI + DeepSeek)│
│ 安全/工具  │ DTO/VO/   │ AOP 日志/    │ @Tool 查询/会话持久化 │
│ 全局异常   │ Entity    │ 告警引擎     │ 流式对话/SEO 事件     │
├───────────┴───────────┴──────────────┴──────────────────────┤
│                    weblog-server（启动入口）                  │
│          7 管理接口 + 7 前台接口 + 14 Service + 11 Mapper    │
└──────────────────────────┬───────────────────────────────────┘
                           │ MyBatis-Plus
                           ▼
            ┌─────────────────────────────┐
            │     MySQL 8.0（15 张表）     │
            │  业务表统一逻辑删除 + 自动填充 │
            └─────────────────────────────┘
```

**模块依赖方向**：`weblog-server → weblog-ai / weblog-monitor → weblog-common → weblog-pojo`，通过 `ApplicationEventPublisher` + `@TransactionalEventListener(AFTER_COMMIT)` 实现跨模块解耦。

---

## 🏃 快速开始

### 环境要求

JDK 17+ · MySQL 8.0+ · Node.js 16+ · Maven 3.6+

### 1️⃣ 初始化数据库

```bash
mysql -u root -p -e "CREATE DATABASE weblog CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -u root -p weblog < sql/weblog.sql
```

### 2️⃣ 配置后端

复制 `application-example.yaml` 为 `application-local.yaml`，填入你的配置：

```yaml
spring:
  application:
    name: WeBlog
  datasource:
    url: jdbc:mysql://localhost:3306/weblog
    username: root
    password: 你的数据库密码
  ai:
    deepseek:
      api-key: ${DEEPSEEK_API_KEY:unconfigured-placeholder}
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7

ai:
  chat-memory:
    max-rounds: 5
    session-timeout-seconds: 21600

# 可选：阿里云 OSS（上传图片）、QQ 邮箱授权码（告警通知）
```

> 🔐 **安全建议**：数据库密码、API Key、JWT 密钥等敏感信息**建议通过环境变量注入**，而非写死在 yaml 中；仓库中仅保留占位符模板。

### 3️⃣ 启动

```bash
# 后端（根目录）
mvn clean install -DskipTests
mvn spring-boot:run -pl weblog-server -DskipTests
# → http://localhost:8081/swagger-ui.html（API 文档）

# 前端
cd weblog-vue3 && npm install && npm run dev
# → http://localhost:6066（/api 自动代理到 8081）
```

---

## 📚 接口概览

**后台**（JWT 认证）：文章/分类/标签/用户 CRUD · 仪表盘统计 · 博客设置 · SEO 重建状态与管理

**前台**（免认证）：`/index` 首页 · `/article` 文章详情 · `/category` / `/tag` 分类标签 · `/archive` 归档 · `/search` 搜索 · `/blog` 博客设置 · `POST /ai/chat/stream/text` 纯文本流式对话 · `/ai/session/*` 会话管理

完整接口文档见启动后的 Swagger UI。

---

## 🧠 关键设计

### AI 问答（Spring AI + DeepSeek + Tool Calling）流程

```text
读者提问 ──► ChatClient.stream()（system 指令 + ai_chat_memory 历史）
                    │
                    ▼
        ToolCallAdvisor 自动调用 @Tool（真实查询 MySQL）
        searchArticles / getArticleDetail / listCategories / listTags / getBlogSetting
                    │
                    ▼
        DeepSeek（spring.ai.deepseek.*，deepseek-chat）逐 token 流式回答
                    │
                    ▼
        纯文本流 + 末尾 ___META___ {"sessionId","sources":[...]}

文章发布/更新 ──► ArticleChangeEvent ──► ArticleSeoChangeListener（AFTER_COMMIT）
                                    └─► SeoRebuildRequestedEvent ──► SeoRebuildService 防抖重建
```

- **模型**：Spring AI 1.1.8 + `spring-ai-starter-model-deepseek`，无需向量库或 Embedding；API Key 由环境变量 `DEEPSEEK_API_KEY` 注入（未配置时博客其他功能仍可正常启动，AI 接口返回「AI 服务未配置，请设置 DEEPSEEK_API_KEY」）
- **数据来源**：`BlogDataProviderImpl` 直查文章/分类/标签/博客设置表；`sources` 由工具调用真实命中收集
- **会话**：24h 过期自动续期，前端 localStorage 持久化 sessionId

### 监控告警流程

```text
请求 → ControllerMonitorAspect（AOP，零侵入）
     ├── 记录 URI/耗时/IP/异常 → LogEvent → 异步持久化 monitor_log
     └── 慢请求（>3s）→ WARN 标记
定时扫描告警规则 → 时间窗口内命中数 ≥ 阈值 → 写告警记录 + 邮件通知
```

### 安全认证流程

```text
登录 → AuthenticationManager 校验 → 签发 JWT → 写入 Redis 白名单
请求 → JwtAuthenticationFilter → 解析 JWT → 校验 Redis 白名单 → SecurityContextHolder
```

---

## 🚢 部署

```bash
# 后端：构建可执行 JAR
mvn clean package -DskipTests
java -jar weblog-server/target/weblog-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod

# 前端：构建静态资源
cd weblog-vue3 && npm run build   # → dist/，交给 Nginx
```

Nginx 关键配置：

```nginx
location / {
    root /path/to/dist;
    index index.html;
    try_files $uri $uri/ /index.html;
}

location /api/ {
    proxy_pass http://localhost:8081/;
    # 后端限流依赖该头识别真实客户端 IP；缺少时所有请求会退化为代理地址，
    # 全站共享同一份限流配额（一个人就能把登录接口锁死）
    proxy_set_header X-Real-IP $remote_addr;
}

# 站点地图由后端动态生成，必须反向代理。
# 否则会被上面的 try_files 兜底成 index.html，搜索引擎会报 sitemap 格式错误。
location = /sitemap.xml {
    proxy_pass http://localhost:8081/sitemap.xml;
}

# robots.txt 是 dist/robots.txt 静态文件，被 try_files 命中即可，无需单独配置
```

### SEO：预渲染与自动重建

前端是 SPA，直接部署的 `index.html` 只有一个空 `<div id="app">`，百度蜘蛛不执行 JS，
抓不到任何内容。因此生产构建必须用 **`npm run build:seo`**（构建 + 预渲染），
它会用无头 Chrome 把每个路由渲染成带正文的静态 HTML。

构建要求：后端已启动（脚本要从 `/sitemap.xml` 和 `/api` 取数据）、安装 devDependencies、有 Chrome/Edge。

**文章发布后自动重建**（可选，默认关闭）：

```yaml
seo:
  site-url: https://www.fanchen.tech
  auto-rebuild:
    enabled: true
    command: bash /www/deploy/weblog-rebuild.sh   # 由你提供的构建脚本
    working-dir: /www/wwwroot/weblog
    debounce-seconds: 60                          # 60 秒内多次变更合并为一次
    timeout-seconds: 600
```

示例脚本 `/www/deploy/weblog-rebuild.sh`：

```bash
#!/usr/bin/env bash
set -euo pipefail

cd /www/wwwroot/weblog/weblog-vue3
npm run build:seo

echo "[$(date '+%F %T')] rebuild done"
```

执行日志写入后端目录下的 `logs/seo-rebuild.log`，状态可通过
`POST /admin/seo/status` 查询，手动触发用 `POST /admin/seo/rebuild`。

> ⚠️ 该方案构建期间 `dist` 会被清空重建（约 1~2 分钟），站点短暂不可用。
> 无法接受的话，把脚本改成构建到 `dist.new` 再切换 Nginx 的软链接。

---

## 📄 致谢

- 本项目前端界面与组件均为独立自研实现，已移除继承而来的第三方 `LICENSE` 文件
- 感谢 [Spring Boot](https://spring.io/projects/spring-boot) · [Vue.js](https://vuejs.org/) · [Naive UI](https://www.naiveui.com/) · [MyBatis-Plus](https://baomidou.com/) · [Spring AI](https://spring.io/projects/spring-ai) · [DeepSeek](https://api-docs.deepseek.com/) 等所有开源依赖

---

<div align="center">

**如果这个项目对你有帮助，欢迎 ⭐ Star 支持！**

📺 相关视频：[B 站演示视频](https://www.bilibili.com/video/BV1WPu56uEWk)

</div>
