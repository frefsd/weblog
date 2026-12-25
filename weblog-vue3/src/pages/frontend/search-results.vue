<script setup>
import { computed, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MagnifyingGlassIcon, SparklesIcon } from '@heroicons/vue/24/outline'
import PublicLayout from '@/layouts/PublicLayout.vue'
import ArticleCard from './components/ArticleCard.vue'
import SkeletonCard from '@/components/SkeletonCard.vue'
import { getSearchMeta, searchArticlesFiltered } from '@/api/frontend/article'

const route = useRoute()
const router = useRouter()
const query = shallowRef(typeof route.query.q === 'string' ? route.query.q : '')
const keyword = computed(() => typeof route.query.q === 'string' ? route.query.q.trim() : '')
const selectedYear = computed(() => {
    const value = Number(route.query.year)
    return Number.isInteger(value) && value > 0 ? value : null
})
const selectedCategoryId = computed(() => {
    const value = Number(route.query.categoryId)
    return Number.isInteger(value) && value > 0 ? value : null
})
const hasFilters = computed(() => Boolean(keyword.value || selectedYear.value || selectedCategoryId.value))
const state = shallowRef('initial')
const articles = shallowRef([])
const total = shallowRef(0)
const current = shallowRef(1)
const size = 10
const meta = shallowRef({ hotKeywords: [], years: [], categories: [] })
const metaState = shallowRef('loading')

let requestToken = 0

async function loadPage(page, scroll = false) {
    const token = ++requestToken
    current.value = page
    if (scroll) document.getElementById('search-results-heading')?.scrollIntoView()
    if (!hasFilters.value) {
        articles.value = []
        total.value = 0
        state.value = 'initial'
        return
    }

    state.value = 'loading'
    try {
        const response = await searchArticlesFiltered({
            keyword: keyword.value,
            current: page,
            size,
            year: selectedYear.value,
            categoryId: selectedCategoryId.value,
        })
        if (token !== requestToken) return
        if (!response?.success) {
            state.value = 'failed'
            return
        }
        articles.value = response.data.records ?? []
        total.value = response.data.total ?? 0
        current.value = response.data.current ?? page
        state.value = 'ready'
    } catch {
        if (token !== requestToken) return
        state.value = 'failed'
    }
}

async function loadMeta() {
    metaState.value = 'loading'
    try {
        const response = await getSearchMeta()
        if (!response?.success) {
            metaState.value = 'failed'
            return
        }
        meta.value = {
            hotKeywords: response.data?.hotKeywords ?? [],
            years: response.data?.years ?? [],
            categories: response.data?.categories ?? [],
        }
        metaState.value = 'ready'
    } catch {
        metaState.value = 'failed'
    }
}

function updateQuery(patch) {
    router.push({ path: '/search', query: { ...route.query, ...patch } })
}

function setKeyword(value) {
    const trimmed = String(value ?? '').trim()
    query.value = trimmed
    updateQuery({ q: trimmed || undefined })
}

function toggleYear(year) {
    updateQuery({ year: selectedYear.value === year ? undefined : year })
}

function toggleCategory(id) {
    updateQuery({ categoryId: selectedCategoryId.value === id ? undefined : id })
}

function resetFilters() {
    query.value = ''
    router.push({ path: '/search' })
}

function submitSearch() {
    setKeyword(query.value)
}

watch(() => route.fullPath, () => {
    query.value = typeof route.query.q === 'string' ? route.query.q : ''
    loadPage(1)
}, { immediate: true })

loadMeta()
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page search-page">
            <header id="search-results-heading" class="wb-page-heading">
                <h1 class="wb-section-title">搜索文章</h1>
                <form class="results-search" role="search" @submit.prevent="submitSearch">
                    <n-input v-model:value="query" aria-label="搜索关键词" placeholder="输入标题或摘要关键词" size="large" maxlength="120" clearable>
                        <template #prefix><n-icon :component="MagnifyingGlassIcon" /></template>
                    </n-input>
                    <n-button type="primary" attr-type="submit" size="large" :disabled="!query.trim()">搜索</n-button>
                </form>
            </header>

            <section class="search-filters" aria-label="搜索筛选">
                <div v-if="metaState === 'ready' && meta.hotKeywords.length" class="filter-row">
                    <span class="filter-label">热门词</span>
                    <div class="filter-chips">
                        <button v-for="word in meta.hotKeywords" :key="word" type="button" class="wb-chip" :class="{ 'is-active': keyword === word }" @click="setKeyword(word)">{{ word }}</button>
                    </div>
                </div>
                <div v-if="metaState === 'ready' && meta.years.length" class="filter-row">
                    <span class="filter-label">年份</span>
                    <div class="filter-chips">
                        <button v-for="year in meta.years" :key="year" type="button" class="wb-chip" :class="{ 'is-active': selectedYear === year }" @click="toggleYear(year)">{{ year }}</button>
                    </div>
                </div>
                <div v-if="metaState === 'ready' && meta.categories.length" class="filter-row">
                    <span class="filter-label">分类</span>
                    <div class="filter-chips">
                        <button v-for="category in meta.categories" :key="category.id" type="button" class="wb-chip" :class="{ 'is-active': selectedCategoryId === category.id }" @click="toggleCategory(category.id)">{{ category.name }}</button>
                    </div>
                </div>
                <p v-else-if="metaState === 'failed'" class="filter-hint" role="status">
                    筛选元数据暂不可用
                    <button type="button" class="filter-retry" @click="loadMeta">重试</button>
                </p>
                <div v-if="hasFilters" class="filter-row filter-row--actions">
                    <button type="button" class="wb-chip filter-clear" @click="resetFilters">清除筛选</button>
                </div>
            </section>

            <section aria-label="搜索结果" :aria-busy="state === 'loading'">
                <p v-if="state === 'ready'" class="site-count result-count" role="status">
                    <template v-if="keyword">“{{ keyword }}”</template><template v-else>筛选结果</template> 共 {{ total }} 条结果
                </p>
                <div v-if="state === 'loading'" class="site-article-list" aria-label="正在加载搜索结果">
                    <SkeletonCard v-for="index in 4" :key="index" />
                </div>
                <div v-else-if="state === 'failed'" class="wb-panel wb-state" role="status">
                    文章搜索失败，请稍后重试。
                    <button type="button" class="wb-action" @click="loadPage(current)">重试</button>
                </div>
                <p v-else-if="state === 'initial'" class="wb-panel wb-state">输入关键词或选择年份、分类，搜索博客文章。</p>
                <div v-else-if="!articles.length" class="wb-panel wb-state no-results">
                    <p>没有找到匹配的文章，试试换个关键词或放宽筛选条件。</p>
                    <RouterLink to="/ai" class="wb-action wb-action--primary"><SparklesIcon aria-hidden="true" /> 问小智</RouterLink>
                </div>
                <div v-else class="site-article-list">
                    <ArticleCard v-for="article in articles" :key="article.id" :article="article" :keyword="keyword" />
                </div>
                <n-pagination v-if="total > size" class="wb-pagination" :page="current" :page-count="Math.ceil(total / size)" :page-slot="5" :disabled="state === 'loading'" @update:page="loadPage($event, true)" />
            </section>
        </main>
    </PublicLayout>
</template>

<style scoped>
.search-page { max-width: 1060px; }
#search-results-heading { scroll-margin-top: calc(var(--wb-header-height) + 14px); }
.results-search { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 8px; width: min(100%, 460px); }
.results-search :deep(.n-button),
.results-search :deep(.n-input) { min-height: 44px; }
.result-count { margin-bottom: 12px; overflow-wrap: anywhere; }
.search-filters { display: grid; gap: 10px; margin: 0 0 20px; padding: 14px 16px; border: 1px solid var(--wb-line); border-radius: 12px; background: var(--wb-glass); }
.filter-row { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.filter-label { color: var(--wb-dim); font: 650 0.76rem/1.4 var(--wb-mono); min-width: 44px; }
.filter-chips { display: flex; flex-wrap: wrap; gap: 6px; min-width: 0; }
.filter-chips .wb-chip.is-active { border-color: var(--wb-accent); background: var(--wb-accent-soft); color: var(--wb-accent); }
.filter-hint { margin: 0; color: var(--wb-dim); font-size: 0.84rem; }
.filter-retry { min-height: 44px; padding: 0 8px; border: 0; background: transparent; color: var(--wb-accent); font-weight: 650; cursor: pointer; }
.filter-clear { color: var(--wb-accent); }
.no-results { gap: 14px; }
.no-results p { margin: 0; }
.no-results .wb-action svg { width: 16px; height: 16px; }
@media (max-width: 480px) {
    .results-search { width: 100%; }
    .search-filters { padding: 12px; }
}
</style>
