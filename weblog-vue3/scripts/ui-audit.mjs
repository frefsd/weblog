/**
 * 浏览器 UI 实测脚本（仅用于 t8 验收，不参与生产构建）。
 * 在 PC 1440/1280 与手机 390/375 视口下检查 WebGL、控制台报错、横向溢出、
 * 关键交互，并输出截图与 JSON 报告。
 */
import { mkdir, writeFile } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import puppeteer from 'puppeteer-core'

const ROOT = path.resolve(fileURLToPath(new URL('..', import.meta.url)))
const OUT = path.join(ROOT, '..', '.ui-audit')
const ORIGIN = process.env.AUDIT_ORIGIN || 'http://127.0.0.1:6066'
const EXEC = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'

const viewports = [
    { name: 'pc-1440', width: 1440, height: 900, mobile: false, dpr: 1 },
    { name: 'pc-1280', width: 1280, height: 800, mobile: false, dpr: 1 },
    { name: 'mobile-390', width: 390, height: 844, mobile: true, dpr: 2 },
    { name: 'mobile-375', width: 375, height: 812, mobile: true, dpr: 2 },
]

const routes = [
    ['home', '/'],
    ['projects', '/projects'],
    ['now', '/now'],
    ['series', '/series'],
    ['dashboard', '/dashboard'],
    ['reading-list', '/reading-list'],
    ['archive', '/archive'],
    ['category', '/category'],
    ['tag', '/tag'],
    ['about', '/about'],
    ['article-8', '/article/8'],
    ['search', '/search?q=Java'],
    ['ai', '/ai'],
    ['notfound', '/no-such-page-404'],
]

await mkdir(OUT, { recursive: true })

const browser = await puppeteer.launch({
    executablePath: EXEC,
    headless: true,
    args: [
        '--no-sandbox',
        '--disable-dev-shm-usage',
        '--use-gl=angle',
        '--use-angle=swiftshader',
        '--enable-webgl',
        '--ignore-gpu-blocklist',
    ],
})

const report = {
    origin: ORIGIN,
    generatedAt: new Date().toISOString(),
    deviceScaleFactorNote: 'DPR=1 on PC, DPR=2 on mobile',
    pages: [],
    interactions: [],
    webglChecks: {},
}

async function inspectPage(page, label, route) {
    const errors = []
    const onConsole = (msg) => {
        if (msg.type() === 'error' || msg.type() === 'warning') {
            const text = msg.text()
            if (/favicon|DevTools/i.test(text)) return
            errors.push({ type: msg.type(), text: text.slice(0, 400) })
        }
    }
    const onPageError = (err) => errors.push({ type: 'pageerror', text: String(err).slice(0, 400) })
    page.on('console', onConsole)
    page.on('pageerror', onPageError)

    try {
        await page.goto(ORIGIN + route, { waitUntil: 'networkidle2', timeout: 60000 })
        await new Promise((r) => setTimeout(r, 900))

        const metrics = await page.evaluate(() => {
            const docEl = document.documentElement
            const body = document.body
            const app = document.querySelector('#app')
            const overflowEls = []
            for (const el of document.querySelectorAll('body *')) {
                const rect = el.getBoundingClientRect()
                if (rect.width === 0 || rect.height === 0) continue
                if (rect.right > window.innerWidth + 2 || rect.left < -2) {
                    const style = getComputedStyle(el)
                    if (style.position === 'fixed' && el.classList.contains('cosmic-backdrop')) continue
                    overflowEls.push({
                        tag: el.tagName.toLowerCase(),
                        cls: String(el.className || '').slice(0, 120),
                        left: Math.round(rect.left),
                        right: Math.round(rect.right),
                    })
                }
            }
            const canvas = document.querySelector('.cosmic-canvas')
            const touchTargets = [...document.querySelectorAll('a, button, input')]
                .map((el) => {
                    const r = el.getBoundingClientRect()
                    return { el: el.tagName.toLowerCase() + '.' + String(el.className || '').slice(0, 50), w: r.width, h: r.height }
                })
                .filter((t) => t.w > 0 && t.h > 0 && (t.w < 44 || t.h < 44))
            return {
                scrollWidth: docEl.scrollWidth,
                clientWidth: docEl.clientWidth,
                innerWidth: window.innerWidth,
                horizontalOverflow: docEl.scrollWidth > window.innerWidth + 1 || body.scrollWidth > window.innerWidth + 1,
                overflowCount: overflowEls.length,
                overflowSample: overflowEls.slice(0, 8),
                textLength: (app?.innerText || '').trim().length,
                title: document.title,
                canvasPresent: Boolean(canvas),
                canvasSize: canvas ? { w: canvas.width, h: canvas.height } : null,
                fallbackActive: Boolean(document.querySelector('.cosmic-hero-canvas.is-fallback')),
                smallTouchTargets: touchTargets.slice(0, 12),
                smallTouchTargetCount: touchTargets.length,
                codeBlocks: document.querySelectorAll('pre, .hljs').length,
                tables: document.querySelectorAll('table').length,
                images: document.querySelectorAll('img').length,
                darkClass: docEl.classList.contains('dark'),
            }
        })

        const shot = path.join(OUT, `${label}-${route.replace(/[^a-z0-9]/gi, '_') || 'home'}.png`)
        await page.screenshot({ path: shot, fullPage: false })
        report.pages.push({ label, route, shot, metrics, errors })
    } finally {
        page.off('console', onConsole)
        page.off('pageerror', onPageError)
    }
}

try {
    for (const vp of viewports) {
        const page = await browser.newPage()
        await page.setViewport({ width: vp.width, height: vp.height, deviceScaleFactor: vp.dpr, isMobile: vp.mobile, hasTouch: vp.mobile })
        for (const [name, route] of routes) {
            await inspectPage(page, vp.name, route)
        }

        // 首页交互专项：搜索弹层打开/关闭、导航跳转、菜单、主题切换
        await page.goto(ORIGIN + '/', { waitUntil: 'networkidle2', timeout: 60000 })
        await new Promise((r) => setTimeout(r, 700))
        const interactions = []

        const searchBtn = await page.$('.search-trigger, .nav-search, [aria-label*="搜索"], .header-search')
        if (searchBtn) {
            await searchBtn.click()
            await new Promise((r) => setTimeout(r, 350))
            const dialogVisible = await page.evaluate(() => {
                const inputs = [...document.querySelectorAll('input')].filter((i) => i.offsetParent !== null)
                return inputs.some((i) => /搜索|search|关键词/i.test(i.placeholder || ''))
            })
            interactions.push({ name: 'search-open', ok: dialogVisible })
            await page.screenshot({ path: path.join(OUT, `${vp.name}-search-open.png`) })
            await page.keyboard.press('Escape')
            await new Promise((r) => setTimeout(r, 250))
        } else {
            interactions.push({ name: 'search-open', ok: false, note: 'search trigger not found' })
        }

        // 点击首页第一张文章卡片跳转
        const cardLink = await page.$('a[href^="/article/"]')
        if (cardLink) {
            await cardLink.click()
            await new Promise((r) => setTimeout(r, 1200))
            const navigated = page.url().includes('/article/')
            interactions.push({ name: 'article-navigation', ok: navigated, url: page.url() })
        } else {
            interactions.push({ name: 'article-navigation', ok: false, note: 'article link not found' })
        }

        report.interactions.push({ label: vp.name, interactions })
        await page.close()
    }

    // WebGL 暂停/释放检查（PC 1440）
    const page = await browser.newPage()
    await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1 })
    await page.goto(ORIGIN + '/', { waitUntil: 'networkidle2', timeout: 60000 })
    await new Promise((r) => setTimeout(r, 1500))
    const initial = await page.evaluate(() => {
        const c = document.querySelector('canvas.cosmic-canvas')
        return {
            canvasCount: document.querySelectorAll('canvas.cosmic-canvas').length,
            fallback: Boolean(document.querySelector('.cosmic-hero-canvas.is-fallback')),
            canvasSize: c ? { w: c.width, h: c.height } : null,
            sceneChildren: window.__cosmicDebug || null,
        }
    })
    // 滚动到页面底部使 Hero 离屏，检查 rAF 是否停止（借由 canvas 存在性/固定决定）
    await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight))
    await new Promise((r) => setTimeout(r, 800))
    const afterScroll = await page.evaluate(() => ({
        scrollY: window.scrollY,
        canvasCount: document.querySelectorAll('canvas.cosmic-canvas').length,
    }))
    // 路由离开首页再返回，检查是否只存在一个 WebGL 画布（释放与重建无泄漏）
    await page.evaluate(() => {
        const link = document.querySelector('a[href="/archive"]')
        if (link) link.click()
    })
    await new Promise((r) => setTimeout(r, 1000))
    const onArchive = await page.evaluate(() => ({
        url: location.pathname,
        canvasCount: document.querySelectorAll('canvas.cosmic-canvas').length,
    }))
    await page.evaluate(() => {
        const link = document.querySelector('a[href="/"]')
        if (link) link.click()
    })
    await new Promise((r) => setTimeout(r, 1500))
    const backHome = await page.evaluate(() => ({
        url: location.pathname,
        canvasCount: document.querySelectorAll('canvas.cosmic-canvas').length,
    }))
    report.webglChecks = { initial, afterScroll, onArchive, backHome }
    await page.close()

    // prefers-reduced-motion 降级检查
    const rmPage = await browser.newPage()
    await rmPage.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1 })
    await rmPage.emulateMediaFeatures([{ name: 'prefers-reduced-motion', value: 'reduce' }])
    await rmPage.goto(ORIGIN + '/', { waitUntil: 'networkidle2', timeout: 60000 })
    await new Promise((r) => setTimeout(r, 1000))
    report.webglChecks.reducedMotion = await rmPage.evaluate(() => ({
        fallback: Boolean(document.querySelector('.cosmic-hero-canvas.is-fallback')),
        canvasCount: document.querySelectorAll('canvas.cosmic-canvas').length,
        heroText: (document.querySelector('.hero-title, h1')?.innerText || '').slice(0, 120),
    }))
    await rmPage.screenshot({ path: path.join(OUT, 'pc-1440-reduced-motion.png') })
    await rmPage.close()
} finally {
    await browser.close()
}

await writeFile(path.join(OUT, 'report.json'), JSON.stringify(report, null, 2), 'utf8')

const summary = {
    total: report.pages.length,
    overflow: report.pages.filter((p) => p.metrics.horizontalOverflow).map((p) => `${p.label}:${p.route}:${p.metrics.overflowCount}`),
    consoleErrors: report.pages.filter((p) => p.errors.length).map((p) => `${p.label}:${p.route}:${p.errors.length}`),
    canvasPresent: report.pages.filter((p) => p.metrics.canvasPresent).map((p) => `${p.label}:${p.route}`),
    smallTouchTargets: report.pages.filter((p) => p.metrics.smallTouchTargetCount > 0).map((p) => `${p.label}:${p.route}:${p.metrics.smallTouchTargetCount}`),
    interactions: report.interactions,
    webglChecks: report.webglChecks,
}
console.log(JSON.stringify(summary, null, 2))
