/**
 * 路由级 SEO 元信息 + JSON-LD 结构化数据。
 *
 * SPA 的 HTML 是空壳，百度蜘蛛不执行 JS，这里的设置主要服务 Google / 分享卡片；
 * 百度收录依赖构建期预渲染（prerender.mjs 抓取 page.content() 固化到 dist/**\/index.html）。
 * 路由切换必须清理旧 JSON-LD 并重置 OG 封面，避免文章页结构化数据残留到列表页。
 */

const SITE_URL = (import.meta.env.VITE_SITE_URL || 'https://www.fanchen.tech').replace(/\/+$/, '')
const SITE_NAME = 'WeBlog'
const SITE_AUTHOR = 'fanchen'
const DEFAULT_DESC = '记录 Java、Spring Boot、Vue 3 与 AI 实践的个人技术博客。'
const DEFAULT_IMAGE = `${SITE_URL}/cat-logo.svg`
const JSONLD_ID = 'wb-json-ld'

function upsertMeta(attrName, attrValue, content) {
    if (content == null) return
    let el = document.head.querySelector(`meta[${attrName}="${attrValue}"]`)
    if (!el) {
        el = document.createElement('meta')
        el.setAttribute(attrName, attrValue)
        document.head.appendChild(el)
    }
    el.setAttribute('content', content)
}

function setCanonical(url) {
    let link = document.getElementById('canonical-link')
    if (!link) {
        link = document.createElement('link')
        link.id = 'canonical-link'
        link.rel = 'canonical'
        document.head.appendChild(link)
    }
    link.setAttribute('href', url)
}

function absoluteUrl(path) {
    if (!path) return `${SITE_URL}/`
    if (/^https?:\/\//i.test(path)) return path
    return SITE_URL + (path.startsWith('/') ? path : `/${path}`)
}

function setJsonLd(nodes) {
    const existing = document.getElementById(JSONLD_ID)
    if (existing) existing.remove()
    if (!Array.isArray(nodes) || !nodes.length) return
    const script = document.createElement('script')
    script.id = JSONLD_ID
    script.type = 'application/ld+json'
    const graph = nodes.filter(Boolean)
    script.textContent = JSON.stringify(graph.length === 1
        ? { '@context': 'https://schema.org', ...graph[0] }
        : { '@context': 'https://schema.org', '@graph': graph })
    document.head.appendChild(script)
}

function breadcrumb(items) {
    return {
        '@type': 'BreadcrumbList',
        itemListElement: items.map((item, index) => ({
            '@type': 'ListItem',
            position: index + 1,
            name: item.name,
            item: absoluteUrl(item.path),
        })),
    }
}

function isoDate(value) {
    if (!value) return undefined
    const normalized = String(value).trim().replace(' ', 'T')
    const date = new Date(normalized)
    return Number.isNaN(date.getTime()) ? undefined : date.toISOString()
}

function setOgImage(image, alt) {
    const url = absoluteUrl(image || DEFAULT_IMAGE)
    upsertMeta('property', 'og:image', url)
    upsertMeta('property', 'og:image:alt', alt || SITE_NAME)
    upsertMeta('name', 'twitter:image', url)
}

const BREADCRUMB_PAGES = {
    '/archive': '文章归档',
    '/category': '分类',
    '/tag': '标签',
    '/about': '关于作者',
    '/projects': '星图项目',
    '/now': '观测日志',
    '/series': '系列专栏',
    '/dashboard': '观测台',
    '/reading-list': '稍后读',
}

/**
 * 路由切换时套用通用 SEO 信息（标题 / 分享信息 / canonical / JSON-LD）。
 */
export function applyRouteSeo(to) {
    const path = to?.path || '/'
    const pageTitle = to?.meta?.title
    const title = pageTitle ? `${pageTitle} - ${SITE_NAME}` : `${SITE_NAME} - 个人技术博客`
    const url = absoluteUrl(path)
    document.title = title

    upsertMeta('name', 'description', DEFAULT_DESC)
    upsertMeta('property', 'og:type', 'website')
    upsertMeta('property', 'og:title', title)
    upsertMeta('property', 'og:description', DEFAULT_DESC)
    upsertMeta('property', 'og:url', url)
    setOgImage(DEFAULT_IMAGE, SITE_NAME)
    setCanonical(url)

    const nodes = []
    if (BREADCRUMB_PAGES[path]) {
        nodes.push(breadcrumb([{ name: '首页', path: '/' }, { name: BREADCRUMB_PAGES[path], path }]))
    } else if (path === '/') {
        nodes.push({
            '@type': 'WebSite',
            name: SITE_NAME,
            url: `${SITE_URL}/`,
            description: DEFAULT_DESC,
            inLanguage: 'zh-CN',
        })
    }
    setJsonLd(nodes)
}

/**
 * 文章详情加载完成后，用文章自身的标题与摘要覆盖通用信息并注入 Article JSON-LD。
 */
export function applyArticleSeo(article) {
    if (!article?.id) return
    const title = `${article.title} - ${SITE_NAME}`
    const desc = article.description || DEFAULT_DESC
    const url = absoluteUrl(`/article/${article.id}`)
    const image = absoluteUrl(article.titleImage || DEFAULT_IMAGE)
    const published = isoDate(article.createTime)
    const modified = isoDate(article.updateTime) || published

    document.title = title
    upsertMeta('name', 'description', desc)
    upsertMeta('property', 'og:type', 'article')
    upsertMeta('property', 'og:title', title)
    upsertMeta('property', 'og:description', desc)
    upsertMeta('property', 'og:url', url)
    setOgImage(image, article.title)
    setCanonical(url)

    const trail = [{ name: '首页', path: '/' }]
    if (article.categoryName) {
        trail.push({ name: article.categoryName, path: '/category' })
    }
    trail.push({ name: article.title, path: `/article/${article.id}` })

    setJsonLd([
        {
            '@type': 'Article',
            headline: article.title,
            description: desc,
            image,
            ...(published ? { datePublished: published } : {}),
            ...(modified ? { dateModified: modified } : {}),
            author: { '@type': 'Person', name: SITE_AUTHOR },
            publisher: {
                '@type': 'Organization',
                name: SITE_NAME,
                logo: { '@type': 'ImageObject', url: DEFAULT_IMAGE },
            },
            mainEntityOfPage: { '@type': 'WebPage', '@id': url },
            inLanguage: 'zh-CN',
        },
        breadcrumb(trail),
    ])
}
