<script setup>
import { computed, nextTick, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useStore } from 'vuex'
import {
    ArrowRightOnRectangleIcon, BookmarkIcon, Bars3Icon, MagnifyingGlassIcon,
    MoonIcon, SunIcon, UserCircleIcon, XMarkIcon,
} from '@heroicons/vue/24/outline'
import SiteSearch from './SiteSearch.vue'
import { showMessage, showModel } from '@/composables/util'
import { useTheme } from '@/composables/theme'

const route = useRoute()
const router = useRouter()
const store = useStore()
const { isDark, toggleTheme } = useTheme()
const searchOpen = shallowRef(false)
const menuOpen = shallowRef(false)
const navigationElement = ref(null)
const menuButton = ref(null)
const brandName = computed(() => store.state.setting?.blogName || 'WeBlog')
const signedIn = computed(() => Boolean(store.state.user?.username))
const themeLabel = computed(() => isDark.value ? '切换到浅色模式' : '切换到深色模式')
const accountOptions = [
    { label: '进入后台', key: 'admin' },
    { label: '退出登录', key: 'logout' },
]

const navigation = [
    { to: '/', label: '首页' },
    { to: '/projects', label: '星图' },
    { to: '/series', label: '专栏' },
    { to: '/now', label: '动态' },
    { to: '/dashboard', label: '观测台' },
    { to: '/reading-list', label: '稍后读' },
    { to: '/category', label: '分类' },
    { to: '/tag', label: '标签' },
    { to: '/archive', label: '归档' },
    { to: '/ai', label: '小智' },
]

watch(() => route.fullPath, () => {
    menuOpen.value = false
    searchOpen.value = false
})

function isCurrent(path) {
    return route.path === path || (path !== '/' && route.path.startsWith(path + '/'))
}

function closeMenu() {
    if (!menuOpen.value) return
    menuOpen.value = false
    menuButton.value?.focus()
}

async function toggleMenu() {
    if (menuOpen.value) {
        closeMenu()
        return
    }
    menuOpen.value = true
    await nextTick()
    navigationElement.value?.querySelector('a')?.focus()
}

function openSearch() {
    menuOpen.value = false
    searchOpen.value = true
}

async function accountAction(command) {
    if (command === 'admin') {
        await router.push('/admin')
        return
    }

    if (command === 'logout') {
        try {
            await showModel('是否确定要退出登录？')
            await store.dispatch('logout')
            showMessage('退出登录成功', 'success')
        } catch {
            // The user cancelled the confirmation dialog.
        }
    }
}
</script>

<template>
    <header class="site-header" @keydown.esc="closeMenu">
        <div class="site-width header-bar">
            <RouterLink to="/" class="site-brand" :title="brandName">
                <span class="brand-name">{{ brandName }}</span>
            </RouterLink>

            <nav id="site-navigation" ref="navigationElement" class="header-nav" :class="{ 'is-open': menuOpen }" aria-label="主导航">
                <RouterLink
                    v-for="{ to, label } in navigation"
                    :key="to"
                    :to="to"
                    class="header-link"
                    :class="{ 'is-current': isCurrent(to) }"
                    @click="closeMenu"
                >
                    {{ label }}
                </RouterLink>
            </nav>

            <div class="header-actions">
                <RouterLink to="/reading-list" class="header-icon" aria-label="稍后读" title="稍后读">
                    <BookmarkIcon aria-hidden="true" />
                </RouterLink>
                <button type="button" class="header-icon search-button" aria-label="搜索文章" title="搜索文章" @click="openSearch">
                    <MagnifyingGlassIcon aria-hidden="true" />
                </button>
                <button type="button" class="header-icon theme-button" :aria-label="themeLabel" :title="themeLabel" @click="toggleTheme">
                    <SunIcon v-if="isDark" aria-hidden="true" />
                    <MoonIcon v-else aria-hidden="true" />
                </button>
                <RouterLink v-if="!signedIn" to="/login" class="header-icon" aria-label="登录" title="登录">
                    <ArrowRightOnRectangleIcon aria-hidden="true" />
                </RouterLink>
                <n-dropdown
                    v-else
                    trigger="click"
                    :options="accountOptions"
                    @select="accountAction"
                >
                    <button type="button" class="header-icon" aria-label="用户菜单" title="用户菜单">
                        <UserCircleIcon aria-hidden="true" />
                    </button>
                </n-dropdown>
                <button
                    ref="menuButton"
                    type="button"
                    class="header-icon menu-toggle"
                    aria-controls="site-navigation"
                    :aria-expanded="menuOpen"
                    :aria-label="menuOpen ? '关闭主导航' : '打开主导航'"
                    @click="toggleMenu"
                >
                    <XMarkIcon v-if="menuOpen" aria-hidden="true" />
                    <Bars3Icon v-else aria-hidden="true" />
                </button>
            </div>
        </div>
        <SiteSearch v-model="searchOpen" />
    </header>
</template>

<style scoped>
.site-header {
    position: sticky;
    top: 0;
    z-index: 50;
    border-bottom: 1px solid var(--wb-line);
    background: var(--wb-panel);
    color: var(--wb-text);
    backdrop-filter: blur(16px) saturate(135%);
    -webkit-backdrop-filter: blur(16px) saturate(135%);
}

.header-bar {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
    align-items: center;
    min-height: calc(var(--wb-header-height) - 1px);
    gap: 24px;
}

.site-brand,
.header-actions,
.header-nav {
    display: flex;
    align-items: center;
    min-width: 0;
}

.site-brand {
    display: inline-flex;
    align-items: center;
    justify-self: start;
    max-width: 100%;
    min-height: 44px;
    color: var(--wb-text);
    font: 700 clamp(1.2rem, 2vw, 1.6rem)/1.2 var(--wb-display);
    letter-spacing: -0.01em;
    transition: color 180ms ease;
}

.brand-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.header-nav { gap: clamp(6px, 1.6vw, 24px); }

.header-link {
    position: relative;
    display: inline-flex;
    align-items: center;
    min-height: max(44px, calc(var(--wb-header-height) - 1px));
    padding-inline: clamp(10px, 1.3vw, 18px);
    color: var(--wb-muted);
    font: 600 clamp(0.95rem, 1.2vw, 1.05rem)/1.2 var(--wb-display);
    white-space: nowrap;
    transition: color 180ms ease, background-color 180ms ease;
}

.site-brand:hover,
.header-link:hover,
.header-link.is-current { color: var(--wb-accent); }

.header-link::after {
    content: "";
    position: absolute;
    inset-inline: 10px;
    bottom: 4px;
    height: 2px;
    border-radius: 2px;
    background: linear-gradient(90deg, var(--wb-accent), var(--wb-cyan));
    box-shadow: 0 0 10px var(--wb-accent-soft);
    transform: scaleX(0);
    transition: transform 220ms ease;
}

.header-link:hover::after,
.header-link:focus-visible::after,
.header-link.is-current::after { transform: scaleX(1); }

.header-actions { justify-content: flex-end; gap: 4px; }

.header-icon {
    display: grid;
    width: 44px;
    height: 44px;
    flex: none;
    place-items: center;
    border-radius: 8px;
    color: var(--wb-muted);
    transition: background-color 180ms ease, color 180ms ease, border-color 180ms ease;
}

.header-icon svg { width: 22px; height: 22px; }
.header-icon:hover { background: var(--wb-accent-soft); color: var(--wb-accent); }
.site-header :where(.site-brand, .header-link, .header-icon):focus-visible { outline-color: var(--wb-accent); }
.header-link:focus-visible { outline-offset: -4px; }
.menu-toggle { display: none; }

@media (max-width: 920px) {
    .header-bar { grid-template-columns: minmax(0, 1fr) auto; gap: 6px; }

    .header-nav {
        position: absolute;
        display: none;
        inset: 100% 0 auto;
        flex-wrap: wrap;
        gap: 4px 8px;
        padding: 10px var(--wb-gutter);
        background: var(--wb-panel);
        border-bottom: 1px solid var(--wb-line);
        box-shadow: var(--wb-shadow);
        backdrop-filter: blur(16px) saturate(135%);
        -webkit-backdrop-filter: blur(16px) saturate(135%);
    }

    .header-nav.is-open { display: flex; }
    .header-link { min-height: 44px; padding-inline: 14px; border-radius: 8px; }
    .header-link.is-current { background: var(--wb-accent-soft); }
    .header-link::after { content: none; }
    .menu-toggle { display: grid; }
}

@media (max-width: 530px) {
    .header-actions { gap: 0; }
    .header-icon svg { width: 21px; height: 21px; }
}
</style>
