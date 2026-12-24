<script setup>
import { shallowRef, watch, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useCookies } from '@vueuse/integrations/useCookies'
import { ChevronDown, CloseOutline } from '@vicons/ionicons5'

const route = useRoute()
const router = useRouter()
const cookie = useCookies()
const dashboard = { title: '仪表盘', path: '/admin' }
const storedTabs = cookie.get('tabList')
const tabs = shallowRef([dashboard])

if (Array.isArray(storedTabs)) {
    const savedTabs = storedTabs.flatMap(item => {
        if (typeof item?.path !== 'string' || item.path === dashboard.path) return []
        const resolved = router.resolve(item.path)
        if (resolved.matched[0]?.path !== '/admin') return []
        return [{ title: resolved.meta.title, path: resolved.path }]
    })
    tabs.value = [dashboard, ...new Map(savedTabs.map(tab => [tab.path, tab])).values()]
}

watch(tabs, (value) => cookie.set('tabList', value, { path: '/admin' }))
watch(() => route.path, (path) => {
    if (route.matched[0]?.path !== '/admin') return
    if (!tabs.value.some(tab => tab.path === path)) {
        tabs.value = [...tabs.value, { title: route.meta.title, path }]
    }
}, { immediate: true })

function activate(path) {
    if (path !== route.path) router.push(path)
}

function closeTab(path) {
    if (path === dashboard.path) return
    const index = tabs.value.findIndex(tab => tab.path === path)
    if (path === route.path) {
        activate((tabs.value[index + 1] || tabs.value[index - 1] || dashboard).path)
    }
    tabs.value = tabs.value.filter(tab => tab.path !== path)
}

const actions = [
    { label: '关闭其他', key: 'others' },
    { label: '关闭全部', key: 'all' },
]

function closeTabs(key) {
    if (key === 'others') {
        tabs.value = tabs.value.filter(tab => tab.path === dashboard.path || tab.path === route.path)
    } else if (key === 'all') {
        tabs.value = [dashboard]
        activate(dashboard.path)
    }
}
</script>

<template>
    <div class="admin-tabs">
        <div class="tabs-list" role="tablist">
            <button
                v-for="tab in tabs"
                :key="tab.path"
                type="button"
                role="tab"
                class="tab-item"
                :class="{ 'is-active': route.path === tab.path }"
                :aria-selected="route.path === tab.path"
                @click="activate(tab.path)"
            >
                <span>{{ tab.title }}</span>
                <n-icon
                    v-if="tab.path !== dashboard.path"
                    class="tab-close"
                    :component="CloseOutline"
                    @click.stop="closeTab(tab.path)"
                />
            </button>
        </div>
        <n-dropdown :options="actions" trigger="click" @select="closeTabs">
            <button type="button" class="wb-icon-button tabs-actions" aria-label="管理页面标签" title="管理页面标签">
                <n-icon :component="ChevronDown" />
            </button>
        </n-dropdown>
    </div>
</template>

<style scoped>
.admin-tabs {
    display: flex;
    min-width: 0;
    align-items: center;
    gap: 10px;
    padding: 6px clamp(12px, 2.4vw, 28px);
    border-top: 1px solid var(--wb-line);
    background: var(--wb-raised);
}

.tabs-list {
    display: flex;
    flex: 1;
    min-width: 0;
    gap: 4px;
    overflow-x: auto;
    scrollbar-width: none;
}
.tabs-list::-webkit-scrollbar { display: none; }

.tab-item {
    display: inline-flex;
    flex: none;
    align-items: center;
    gap: 6px;
    min-height: 36px;
    padding: 0 12px;
    border: 1px solid transparent;
    border-radius: 6px;
    background: transparent;
    color: var(--wb-muted);
    font-size: 0.82rem;
    font-weight: 600;
    cursor: pointer;
    transition: color 150ms ease, background-color 150ms ease, border-color 150ms ease;
}
.tab-item:hover { color: var(--wb-accent); }
.tab-item.is-active {
    border-color: var(--wb-line);
    background: var(--wb-panel);
    color: var(--wb-accent);
}
.tab-close { font-size: 13px; padding: 2px; border-radius: 4px; }
.tab-close:hover { background: var(--wb-hover); }
.tabs-actions { min-height: 44px; width: 44px; border-color: transparent; }
</style>
