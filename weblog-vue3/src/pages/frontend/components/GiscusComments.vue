<script setup>
/**
 * Giscus（GitHub Discussions）评论组件，零后端。
 * data-repo-id / data-category-id 未配置时显示「评论未启用」占位，不加载外部脚本、不报错、不阻塞。
 * 主题随站点深浅模式联动；Giscus 官方脚本在 iframe 内渲染，容器限制宽度避免横向溢出。
 */
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ChatBubbleLeftRightIcon } from '@heroicons/vue/24/outline'
import { useTheme } from '@/composables/theme'

const GISCUS_SCRIPT = 'https://giscus.app/client.js'
const REPO = 'frefsd/weblog'
const REPO_ID = import.meta.env.VITE_GISCUS_REPO_ID || ''
const CATEGORY_ID = import.meta.env.VITE_GISCUS_CATEGORY_ID || ''
const CATEGORY = import.meta.env.VITE_GISCUS_CATEGORY || 'Announcements'

const { isDark } = useTheme()
const enabled = Boolean(REPO_ID && CATEGORY_ID)
const host = ref(null)

const giscusTheme = computed(() => isDark.value
    ? (import.meta.env.VITE_GISCUS_THEME_DARK || 'dark_dimmed')
    : (import.meta.env.VITE_GISCUS_THEME_LIGHT || 'light'))

let scriptElement = null
let iframeElement = null
let observer = null

function cleanup() {
    observer?.disconnect()
    observer = null
    if (scriptElement) {
        scriptElement.onload = null
        scriptElement.onerror = null
        scriptElement.remove()
        scriptElement = null
    }
    if (iframeElement) {
        iframeElement.remove()
        iframeElement = null
    }
    if (host.value) host.value.innerHTML = ''
}

function mountGiscus() {
    if (!enabled || !host.value) return
    cleanup()

    scriptElement = document.createElement('script')
    scriptElement.src = GISCUS_SCRIPT
    scriptElement.async = true
    scriptElement.crossOrigin = 'anonymous'
    scriptElement.setAttribute('data-repo', REPO)
    scriptElement.setAttribute('data-repo-id', REPO_ID)
    scriptElement.setAttribute('data-category', CATEGORY)
    scriptElement.setAttribute('data-category-id', CATEGORY_ID)
    scriptElement.setAttribute('data-mapping', 'pathname')
    scriptElement.setAttribute('data-strict', '0')
    scriptElement.setAttribute('data-reactions-enabled', '1')
    scriptElement.setAttribute('data-emit-metadata', '0')
    scriptElement.setAttribute('data-input-position', 'bottom')
    scriptElement.setAttribute('data-theme', giscusTheme.value)
    scriptElement.setAttribute('data-lang', 'zh-CN')
    scriptElement.setAttribute('data-loading', 'lazy')
    scriptElement.onerror = () => {
        cleanup()
    }

    observer = new MutationObserver(() => {
        iframeElement = host.value?.querySelector('iframe.giscus-frame') ?? null
        if (iframeElement) observer?.disconnect()
    })
    observer.observe(host.value, { childList: true, subtree: true })
    scriptElement.addEventListener('load', () => {
        observer?.disconnect()
        observer = null
    }, { once: true })
    host.value.appendChild(scriptElement)
}

function syncTheme() {
    if (!iframeElement?.contentWindow) return
    try {
        iframeElement.contentWindow.postMessage(
            { giscus: { setConfig: { theme: giscusTheme.value } } },
            'https://giscus.app',
        )
    } catch {
        // 跨域 iframe 不可访问时忽略
    }
}

onMounted(mountGiscus)
watch(giscusTheme, syncTheme)
watch(isDark, () => {
    // 主题由 postMessage 热更新；仅当脚本未成功挂载时重挂
    if (enabled && !iframeElement) mountGiscus()
})
onBeforeUnmount(cleanup)
</script>

<template>
    <section class="giscus-section" aria-label="文章评论">
        <header class="giscus-head">
            <h2><ChatBubbleLeftRightIcon aria-hidden="true" /> 评论</h2>
            <span>基于 GitHub Discussions</span>
        </header>
        <div v-if="enabled" ref="host" class="giscus-host"></div>
        <div v-else class="wb-panel giscus-disabled" role="status">
            <p>评论未启用 · 配置 Giscus 仓库与分类 ID 后开放</p>
        </div>
    </section>
</template>

<style scoped>
.giscus-section {
    margin-top: clamp(26px, 4vw, 44px);
    padding-top: clamp(18px, 3vw, 28px);
    border-top: 1px solid var(--wb-line);
    min-width: 0;
}
.giscus-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
    margin-bottom: 14px;
}
.giscus-head h2 {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 0;
    font: 700 1.2rem/1.35 var(--wb-display);
}
.giscus-head svg { width: 18px; height: 18px; color: var(--wb-accent); }
.giscus-head span { color: var(--wb-dim); font-size: 0.78rem; }
.giscus-host { width: 100%; max-width: 100%; overflow: hidden; border-radius: 12px; }
.giscus-disabled { padding: 18px; border-radius: 12px; color: var(--wb-muted); font-size: 0.9rem; }
.giscus-disabled p { margin: 0; }
</style>
