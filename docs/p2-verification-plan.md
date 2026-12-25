# t12 — P2 增长与体验：方案评估与独立验证口径（测试工程师草案）

状态：**方案评估 / 验收口径草案**，供 team-leader 确认后再由 backend-engineer-v2 / frontend-engineer-v2 实现。本轮不修改任何业务代码、SQL、配置或前端页面；仅新增本测试交付文档。

基线证据（2026-12-25 实测）：
- `weblog-vue3/scripts/prerender.mjs`（354 行）：从 `GET /sitemap.xml` 读取 URL 列表，用 headless Chrome 渲染后写 `dist/<route>/index.html`；`serveStatic()` 对 `dist` 下真实文件按扩展名 MIME 直出（`.xml → application/xml; charset=utf-8`），静态目录穿越有 `isUnderDist()` 防护；带扩展名缺失返回 404。
- `weblog-server/.../SitemapController.java`：`GET /sitemap.xml` 动态生成，固定页 5 个 + 未删除文章 `/article/{id}`，`seo.site-url` 默认 `https://www.fanchen.tech`。
- `weblog-common/.../SecurityConfig.java`：匿名放行 `/sitemap.xml`、`/robots.txt`、`/article/**` 等；其余默认 `authenticated()`。
- `weblog-common/.../MailNotifier.java`：仅 `sendAlert(ruleName, logLevel, triggerCount, threshold, errorMessage)`，收件人单一 `alert.email`，不含批量订阅能力；真实 SMTP 发信依赖 `spring.mail.*` 配置。
- `weblog-vue3/src/composables/seo.js` + `weblog-vue3/index.html` + `dist/article/1/index.html`：文章详情页已通过 `applyArticleSeo()` 注入 `description/og:title/og:description/og:url/og:image` 与 `canonical`；预渲染产物中已实测存在 `<link id="canonical-link" rel="canonical" href="https://www.fanchen.tech/article/1">` 与文章自有 `og:image`（OSS 绝对 URL）。目前**无 `<script type="application/ld+json">`**、无 RSS link、无稍后读能力。
- `weblog-server/.../ArticleServiceImpl.java` + `ArticleChangeEvent.java` + `ArticleSeoChangeListener.java` + `SeoRebuildService.java`：文章发布/更新/删除在事务内发 `ArticleChangeEvent(CREATED|UPDATED|DELETED)`，`AFTER_COMMIT` 触发 `SeoRebuildRequestedEvent`，防抖后执行 `seo.auto-rebuild.command`（默认关闭）。
- `ArticleFrontendDetailVO` 已有 `title/description/titleImage/content/createTime/updateTime/categoryName/tags`，足以生成 JSON-LD 与 RSS（无需新增字段）。
- 环境现状：MySQL 3306 / Redis 6379 在监听，8081/6066 未启动；`smtp.qq.com:587` 出站 TCP 超时（3s）；`DEEPSEEK_API_KEY` 真实 Key 无效为既有已知阻塞。

---

## 1) RSS：推荐构建期预渲染阶段生成 `/rss.xml`（零新表、零后端新接口）

### 方案评估
- **推荐**：扩展 `weblog-vue3/scripts/prerender.mjs`，在拉完 sitemap URL 后、浏览器渲染前（或同一轮）调用站点现有匿名 `POST /article/search`（`{keyword:"", current:1, size:N}`；注意分页上限，必要时按页循环直到取全未删除文章）或复用预渲染已抓到的详情页数据，按 RSS 2.0 规范生成 `dist/rss.xml`。
  - 通道字段：`title`、`link`（`seo.site-url`）、`description`、`language zh-CN`、`lastBuildDate`、`atom:link rel="self"`；
  - 条目字段：`title`、`link`（`{SITE_URL}/article/{id}`）、`guid isPermaLink="true"`、`description`（文章 description 或摘要，XML 转义）、`pubDate`（RFC 822，`createTime` ISO→GMT/UTC 转换）、`category`（可选，分类名）。
  - 在 `index.html`（或预渲染阶段统一向所有页面 `<head>`）注入 `<link rel="alternate" type="application/rss+xml" title="WeBlog RSS" href="/rss.xml">`。
- **为何不优先后端实时 `GET /rss.xml`**：后端生成需在 `SecurityConfig` 追加匿名放行、新增 Controller、并在 Nginx 增加 `/rss.xml` 反代（否则被 SPA `try_files` 兜底为首页 HTML）；而预渲染机制、静态直出与 `ArticleChangeEvent → SeoRebuildService` 自动重建已就绪，`dist/rss.xml` 与文章预渲染页面同一批次更新，符合「零新表、几乎零成本」。
  - 若后续要求「不发版即可秒级更新订阅源」，可再切后端 `/rss.xml`（需 team-leader 另行确认 Nginx 配置）。
- **关键注意**：不能把 `/rss.xml` 放进 `sitemap.xml` 的 `<loc>`（sitemap 是 HTML 页面清单，预渲染脚本会把非 HTML URL 当成路由渲染）；`robots.txt` 无需改。

### 订阅验证口径（可执行判据）
1. 后端启动 + `npm run build:seo` exitCode 0，产物 `weblog-vue3/dist/rss.xml` 存在且 `Content-Type` 为 `application/xml`（`prerender.mjs` 静态服务实测）或生产 Nginx `application/rss+xml; charset=utf-8`。
2. 用 XML 解析器（Node `fast-xml-parser`/Python `xml.etree`，不得仅靠正则）解析成功：根 `<rss version="2.0">`、`<channel>` 必填字段非空、条目数等于文章中未删除条数（与 `/sitemap.xml` 的 `/article/\d+` 集合逐条比对一致）。
3. 每条 `<link>`/`<guid>` 为 `https://www.fanchen.tech/article/{id}` 绝对地址；`<pubDate>` 为合法 RFC 822；标题/摘要含 `<`、`&`、引号、中文时 XML 实体正确转义且解析后还原；无 `CDATA` 破坏与未转义控制字符。
4. 首页及文章预渲染 HTML `<head>` 含 `<link rel="alternate" type="application/rss+xml" ... href="/rss.xml">`；HTTP `GET /rss.xml` 返回 200 而非 SPA index.html。
5. 回归：sitemap URL 集合与预渲染页数不变（15/15 基线），`/sitemap.xml` 不新增 rss.xml；文章新增/删除触发 SEO 重建后 `rss.xml` 条目同步增减。

---

## 2) 邮件订阅：需新表 `subscriber` + 扩展 `MailNotifier`，先定最小契约

### 最小契约草案（报 team-leader 确认后交 backend-engineer-v2 实现）
- **DDL**（新增 `docs/sql/migration-p2-subscriber.sql` + 同步 `docs/sql/weblog.sql`）：
  `subscriber(id BIGINT AUTO_INCREMENT PK, email VARCHAR(255) NOT NULL, status TINYINT NOT NULL DEFAULT 1 COMMENT '1=已订阅 0=已退订', unsubscribe_token VARCHAR(64) NOT NULL UNIQUE, subscribe_time DATETIME NOT NULL, unsubscribe_time DATETIME NULL, is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL, update_time DATETIME NOT NULL, UNIQUE KEY uk_subscriber_email(email))`
  - 不复用 `alert.email` 作为订阅列表；退订采用唯一 token 的匿名 GET 链接，不要求登录。
- **MailNotifier 复用方式**（`weblog-common`）：保留 `sendAlert` 不动，新增 `sendArticleNotification(String to, String subject, String articleTitle, String articleUrl, String unsubscribeUrl)` 与 `sendSubscribeVerify(...)`（如需双重确认），底层的 `JavaMailSender`/`from` 复用；发送失败仅记 error 日志并返回 false，不阻塞文章发布事务。
- **匿名接口**（`SecurityConfig` 仅放行以下三段，均走 `Result<T>`、限流 `RateLimiter` 按 IP 维度如 5 次/10 分钟）：
  - `POST /subscriber/subscribe` `{email}` → 校验邮箱格式、大小写归一/去空格；已订阅返回幂等成功；退订过可重新订阅（置 status=1、刷新 token/time）；返回 `{success:true,message:"订阅成功"}`。
  - `GET /subscriber/unsubscribe?token=...` → 匹配 token 且 status=1 则置 0 + `unsubscribe_time`，返回纯文本/简单 HTML 提示；非法 token 返回 400。
  - （可选，若启用双确认）`GET /subscriber/verify?token=...`。
- **文章发布联动**（复用既有事件，不改发布接口契约）：新增 `@TransactionalEventListener(phase = AFTER_COMMIT)` 监听 `ArticleChangeEvent`，**仅 `CREATED`** 时触发；`@Async` 独立线程池读取 `subscriber WHERE status=1 AND is_deleted=0`，逐条发送「新文章：{title} + {SITE_URL}/article/{id} + 退订链接」，单条异常隔离，不回滚文章发布；`site-url` 复用 `seo.site-url`。
- **隐私与安全**：接口绝不返回订阅者列表/邮箱；数据库明文邮箱仅管理员可见；退订链接不可枚举（token ≥32 字符随机 UUID）；避免群发时收件人互相可见（逐封发送，不用 `setTo(String[])`）。

### 验证口径
1. `mvn -DskipTests compile`、`mvn test` 全过；SQL UP/DOWN 可在 MySQL 3306 上执行与回滚；检查 `uk_subscriber_email` 唯一约束。
2. 匿名 `POST /subscriber/subscribe`：合法邮箱 200 且落库 status=1；重复订阅幂等且不新增行；非法邮箱 400；超限流返回明确提示。
3. 匿名 `GET /subscriber/unsubscribe?token=...`：置 status=0 且后续发布不再发送；非法 token 不改动任何数据；再次订阅可恢复。
4. 发布一篇新文章（admin JWT）→ 异步发送日志覆盖所有 status=1 订阅者，标题/文章绝对链接/退订链接正确；**UPDATED / DELETED 不发信**；SMTP 不可用或 `spring.mail` 未配置时发布接口仍 200 成功且仅记录告警日志（不阻塞、不抛 500）。
5. 未认证访问 `/subscriber/**`（除放行端点）返回 401；订阅数据不从任何匿名接口泄漏。

### 阻塞与需决策事项
- **问题/阻塞**：实测 `curl telnet://smtp.qq.com:587` 3s 超时，且 `application-{local,druid}.yaml` 中明文存放 SMTP 授权码（既有安全问题）。
- **影响**：无法在测试环境完成真实邮件投递与收件箱验收；真实 SMTP 连通性与凭据有效性未提供。
- **需要 team-leader 决策**：
  1. 邮件订阅是否采用「订阅即生效」还是「双重确认（double opt-in）」？
  2. 测试环境是否提供可用的 SMTP（host/port/凭据，建议环境变量注入而非明文配置文件），或允许用 MockJavaMailSender / 本地 GreenMail 做契约与联动验收，真实投递留到生产前补验？
  3. 是否将现有 `application-local.yaml`/`application-druid.yaml` 中的明文 SMTP 密码迁移到环境变量（建议纳入本次或单列安全修复）？

---

## 3) 稍后读 / 阅读清单：纯 localStorage，零后端

### 方案要点（交 frontend-engineer-v2）
- 独立 composable（如 `weblog-vue3/src/composables/reading-list.js`）+ 前台入口：文章卡片与详情页「稍后读 / 已加入」按钮，以及 `PublicLayout` Header 或独立页可见的阅读清单抽屉/列表（可移除、跳转、清空）；列表按加入时间倒序，仅存 `{id, title, description, titleImage, categoryName, createTime, addedAt}`，不存正文。
- 存储键固定（建议 `weblog_reading_list_v1`），`JSON.parse` 包 `try/catch`，损坏数据兜底为空数组；写入失败（隐私模式/配额满）不阻塞页面；SSR/预渲染阶段不访问 `localStorage`（仅在 `onMounted`/事件中调用）。
- 无障碍与移动端：按钮 `aria-pressed` 与可读标签、44px 触摸目标、遵循深空玻璃主题与响应式；无后端请求、无新路由或路由不进入 sitemap。

### 验证口径（浏览器实测，Chrome 无头 + Puppeteer）
1. 静态检查：新增代码零 `/api` 调用、零后端接口/表/配置变更；`grep -R "reading" weblog-server` 无新增接口。
2. 加入/移除/重复点击/清空/跳转正确；刷新页面与关闭重开浏览器后列表仍在（localStorage 持久化）；多标签页 `storage` 事件同步（若实现）。
3. 数据损坏（手动设置 `localStorage['weblog_reading_list_v1']='{bad json'`）与禁用存储时不抛异常、页面仍可用；XSS：列表标题含 `<img onerror>` 时按文本渲染（不 `v-html`）。
4. `npm run build` 与 `npm run build:seo` 通过且预渲染页面无 `localStorage is not defined` 报错；PC 1440/1280 与手机 390/375 下 0 console error、0 horizontal overflow、触摸目标 ≥44px。
5. 不产生 SEO 回归：sitemap URL 集合不变、预渲染页数仍 15/15、`robots.txt` 不变。

---

## 4) JSON-LD Article / BreadcrumbList 与统一 OG 封面：注入预渲染 HTML

### 方案要点
- 在 `weblog-vue3/src/composables/seo.js` 扩展（与 `applyRouteSeo`/`applyArticleSeo` 同一生命周期）：
  - 统一 OG 封面 `DEFAULT_IMAGE` 为站点绝对地址（当前 `${SITE_URL}/cat-logo.svg`），所有页面 `<meta property="og:image">` 必存在且为 `https://` 绝对路径；文章页优先文章 `titleImage`（绝对化），缺失时回落统一封面；同时补 `og:image:alt`、`twitter:image`。
  - 文章页注入 `<script type="application/ld+json">`：`@context: https://schema.org`、`@type: Article`，`headline=article.title`、`description`、`image`（绝对 URL）、`datePublished`（createTime 转 ISO 8601）、`dateModified`（updateTime 或 createTime）、`author` (`@type: Person`, `name`: 博客设置 author 或 `fanchen`)、`publisher` (`@type: Organization`, `name: WeBlog`, `logo` 统一封面)、`mainEntityOfPage: { "@type": "WebPage", "@id": canonical }`。
  - 文章页与分类/标签/归档页注入 `BreadcrumbList`：`itemListElement` 为 `ListItem`（`position` 从 1 递增，`name`、`item` 绝对 URL），文章页路径如「首页 → 分类名(可选) → 文章标题」，末项可省略 `item` 或指向当前页。
  - 首页可加 `WebSite`/`Blog`，非必需；路由切换离开文章页时**必须移除或替换旧 JSON-LD**，避免列表页残留文章结构化数据（与现有 `og:image` 重置同理）。
- 由于 `prerender.mjs` 抓取的是 `page.content()`，`<head>` 内由 JS 注入的 `<script type="application/ld+json">` 会自然进入预渲染 HTML，爬虫无需执行 JS 即可读到，零额外后端成本。

### 验证口径
1. 构建：`npm run build`、`npm run build:seo` exitCode 0，15/15 预渲染成功、0 失败（与 t8 基线一致）。
2. 对全部 15 个预渲染 `dist/**/index.html` 遍历：每个页面 `<meta property="og:image">` 存在且为 `https://` 绝对地址（无空值、无相对路径、无 `undefined`）；`og:title`、`og:description`、`og:url`、`canonical` 与该路由一致；文章页 `og:image` 与文章 `titleImage`（如有）一致，非文章页统一为封面。
3. 结构化数据校验：用 JSON-LD 解析/校验（提取 `<script type="application/ld+json">` → `JSON.parse` 每个 script 必须是合法 JSON，且 `@context=https://schema.org`）；文章页包含 `Article` 与 `BreadcrumbList` 两类（或各一个 script / @graph），必填字段非空、日期为 ISO 8601、`image`/`mainEntityOfPage`/`item` 为绝对 URL；BreadcrumbList `position` 连续从 1 开始。
4. 客户端路由切换实测：文章页 → `/` 或 `/archive` 后 `document.head` 不再含 `Article` JSON-LD，且 `og:image` 已重置为统一封面；预渲染 HTML 不含 `class="dark"`（不破坏 `stripThemeClass`）。
5. SEO 不回归：`GET /sitemap.xml` URL 数量与集合不变、无 `/api`、无 `/admin`、无已删除文章；`dist/robots.txt` 不变；预渲染页面正文长度 ≥20 字符且无「正在加载/加载失败」；浏览器控制台 0 error / 0 warning（PC 与手机视口）。

---

## 阻塞与上报汇总（给 team-leader 决策）
1. **SMTP 出站不可达**：`smtp.qq.com:587` 3s 超时；邮件订阅真实发信需环境提供可用 SMTP 或明确允许 Mock 验收。另 `application-local.yaml`/`application-druid.yaml` 明文 SMTP 授权码建议改环境变量。
2. **DeepSeek Key 401**：已知阻塞，与 P2 四项无直接依赖；P0/P1 全项目回归验收时仍需有效 Key 才能补验真实工具调用与流式回答。
3. **服务未启动**：8081/6066 当前未运行（MySQL 3306 / Redis 6379 已监听），实施后验收需启动后端 local profile + 前端 dev 服务；t13 完成后的 P0 全项目回归将按此执行。
4. **口径待确认**：RSS 采用预渲染静态 `/rss.xml`（推荐）还是后端实时接口；邮件订阅是否 double opt-in；稍后读入口放 Header 抽屉还是独立页面；JSON-LD 是否仅文章页或同时覆盖分类/标签/归档。
