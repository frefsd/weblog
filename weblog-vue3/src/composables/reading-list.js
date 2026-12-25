/**
 * 稍后读（纯 localStorage，零后端）。
 * 仅存文章元信息，不存正文；预渲染阶段不访问 localStorage，仅在 onMounted / 用户事件中调用。
 */
import { onBeforeUnmount, onMounted, shallowRef } from 'vue'

export const READING_LIST_KEY = 'weblog_reading_list_v1'
const MAX_ITEMS = 200

function validBrowser() {
    return typeof window !== 'undefined' && typeof window.localStorage !== 'undefined'
}

function normalizeItem(raw) {
    if (!raw || typeof raw !== 'object') return null
    const id = Number(raw.id)
    if (!Number.isFinite(id) || id <= 0) return null
    const text = (value, max) => typeof value === 'string' ? value.slice(0, max) : ''
    return {
        id,
        title: text(raw.title, 200),
        description: text(raw.description, 500),
        titleImage: text(raw.titleImage, 500),
        categoryName: text(raw.categoryName, 80),
        createTime: text(raw.createTime, 40),
        addedAt: Number(raw.addedAt) || 0,
    }
}

function safeRead() {
    if (!validBrowser()) return []
    try {
        const raw = window.localStorage.getItem(READING_LIST_KEY)
        if (!raw) return []
        const parsed = JSON.parse(raw)
        if (!Array.isArray(parsed)) return []
        const seen = new Set()
        return parsed.map(normalizeItem).filter(item => {
            if (!item || seen.has(item.id)) return false
            seen.add(item.id)
            return true
        }).slice(0, MAX_ITEMS)
    } catch {
        return []
    }
}

function safeWrite(items) {
    if (!validBrowser()) return false
    try {
        window.localStorage.setItem(READING_LIST_KEY, JSON.stringify(items))
        return true
    } catch {
        return false
    }
}

export function useReadingList() {
    const items = shallowRef([])
    let initialized = false

    function refresh() {
        items.value = safeRead().sort((a, b) => b.addedAt - a.addedAt || b.id - a.id)
    }

    function initialize() {
        if (initialized) return
        initialized = true
        refresh()
        if (validBrowser()) window.addEventListener('storage', onStorage)
    }

    function onStorage(event) {
        if (event.key === READING_LIST_KEY || event.key === null) refresh()
    }

    function dispose() {
        if (validBrowser()) window.removeEventListener('storage', onStorage)
        initialized = false
    }

    function has(id) {
        const target = Number(id)
        return items.value.some(item => item.id === target)
    }

    function add(article) {
        if (!article?.id) return false
        const id = Number(article.id)
        if (!Number.isFinite(id) || id <= 0) return false
        const next = items.value.filter(item => item.id !== id)
        const entry = normalizeItem({
            id,
            title: article.title,
            description: article.description,
            titleImage: article.titleImage,
            categoryName: typeof article.categoryName === 'string'
                ? article.categoryName
                : article.category?.name,
            createTime: article.createTime,
            addedAt: Date.now(),
        })
        if (!entry) return false
        next.unshift(entry)
        items.value = next.slice(0, MAX_ITEMS)
        safeWrite(items.value)
        return true
    }

    function remove(id) {
        const target = Number(id)
        items.value = items.value.filter(item => item.id !== target)
        safeWrite(items.value)
    }

    function toggle(article) {
        if (!article?.id) return false
        if (has(article.id)) {
            remove(article.id)
            return false
        }
        return add(article)
    }

    function clear() {
        items.value = []
        safeWrite([])
    }

    onMounted(initialize)
    onBeforeUnmount(dispose)

    return { items, has, add, remove, toggle, clear, refresh }
}
