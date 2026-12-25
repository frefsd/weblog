<script setup>
import { onBeforeUnmount, onMounted, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRightIcon, CodeBracketIcon } from '@heroicons/vue/24/outline'
import PublicLayout from '@/layouts/PublicLayout.vue'
import P0SectionState from './components/P0SectionState.vue'
import { getSeriesDetail, getSeriesList } from '@/api/frontend/series'
import { useP0Resource } from '@/composables/p0Data'

const route = useRoute()
const router = useRouter()
const list = useP0Resource(getSeriesList)
const activeId = shallowRef(null)
const detail = shallowRef(null)
const detailState = shallowRef('idle')

function formatDate(value) {
    return String(value ?? '').slice(0, 10)
}

async function selectSeries(id) {
    activeId.value = id
    detail.value = null
    detailState.value = 'loading'
    try {
        const response = await getSeriesDetail(id)
        if (activeId.value !== id) return
        if (!response?.success) {
            detailState.value = 'failed'
            return
        }
        detail.value = response.data
        detailState.value = 'ready'
    } catch {
        if (activeId.value === id) detailState.value = 'failed'
    }
}

watch(() => list.items, (items) => {
    if (!items.length) return
    const queryId = Number(route.query.id)
    const target = items.find(item => Number(item.id) === queryId) ?? items[0]
    if (target && activeId.value !== target.id) selectSeries(target.id)
}, { immediate: true })

function chooseSeries(id) {
    router.replace({ path: '/series', query: { id } })
    selectSeries(id)
}

onMounted(list.load)
onBeforeUnmount(() => {
    list.cancel()
    activeId.value = null
})
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page p0-page">
            <header class="wb-page-heading">
                <div>
                    <span class="p0-kicker">LEARNING PATH / SERIES</span>
                    <h1 class="wb-section-title">系列专栏</h1>
                    <p class="p0-lead">按学习路径组织的文章合集，循序渐进修完一条完整轨道。</p>
                </div>
                <RouterLink to="/" class="wb-action">返回首页</RouterLink>
            </header>

            <P0SectionState :state="list.state" :empty="list.state === 'ready' && !list.items.length" empty-text="暂未开放系列专栏" failed-text="系列专栏加载失败，请稍后重试。" :rows="3" @retry="list.load" />
            <div v-if="list.state === 'ready' && list.items.length" class="p0-series-layout">
                <nav class="p0-series-nav" aria-label="系列列表">
                    <button
                        v-for="item in list.items"
                        :key="item.id"
                        type="button"
                        class="wb-panel p0-series-tab"
                        :class="{ 'is-active': activeId === item.id }"
                        @click="chooseSeries(item.id)"
                    >
                        <strong>{{ item.name }}</strong>
                        <small>{{ item.articleCount ?? 0 }} 篇文章</small>
                    </button>
                </nav>

                <section class="wb-panel p0-series-detail" aria-live="polite">
                    <div v-if="detailState === 'loading'" class="p0-loading" aria-busy="true">
                        <span class="skeleton p0-loading-line"></span>
                        <span class="skeleton p0-loading-line"></span>
                        <span class="skeleton p0-loading-line p0-loading-line--short"></span>
                    </div>
                    <div v-else-if="detailState === 'failed'" class="wb-state" role="status">
                        <p>系列详情加载失败，请稍后重试。</p>
                        <button type="button" class="wb-action" @click="selectSeries(activeId)">重新加载</button>
                    </div>
                    <template v-else-if="detail?.series">
                        <div class="p0-detail-cover">
                            <img v-if="detail.series.cover" :src="detail.series.cover" alt="" loading="lazy" decoding="async" />
                            <CodeBracketIcon v-else aria-hidden="true" />
                        </div>
                        <h2>{{ detail.series.name }}</h2>
                        <p v-if="detail.series.description" class="p0-detail-desc">{{ detail.series.description }}</p>
                        <p class="p0-detail-count">本系列共 {{ detail.articles?.length ?? detail.series.articleCount ?? 0 }} 篇文章</p>
                        <ol v-if="detail.articles?.length" class="p0-article-list">
                            <li v-for="(article, index) in detail.articles" :key="article.articleId">
                                <RouterLink :to="{ name: 'ArticleDetail', params: { id: article.articleId } }" class="p0-article-link">
                                    <span class="p0-order">{{ String(article.seriesOrder ?? index + 1).padStart(2, '0') }}</span>
                                    <span class="p0-article-text">
                                        <strong>{{ article.title }}</strong>
                                        <small v-if="article.createTime">{{ formatDate(article.createTime) }}</small>
                                    </span>
                                    <ArrowRightIcon aria-hidden="true" />
                                </RouterLink>
                            </li>
                        </ol>
                        <p v-else class="wb-state">该系列暂无已发布文章</p>
                    </template>
                </section>
            </div>
        </main>
    </PublicLayout>
</template>

<style scoped>
.p0-page { min-width: 0; }
.p0-kicker { display: inline-block; margin-bottom: 6px; color: var(--wb-dim); font: 650 0.72rem/1.2 var(--wb-mono); letter-spacing: 0.14em; }
.p0-lead { margin: 10px 0 0; color: var(--wb-muted); font-size: 0.94rem; }
.p0-series-layout { display: grid; grid-template-columns: minmax(220px, 290px) minmax(0, 1fr); gap: 16px; align-items: start; }
.p0-series-nav { display: grid; gap: 10px; }
.p0-series-tab {
    display: grid;
    gap: 4px;
    width: 100%;
    min-height: 56px;
    padding: 12px 14px;
    border-radius: 10px;
    color: var(--wb-text);
    text-align: left;
    cursor: pointer;
    transition: border-color 160ms ease, background-color 160ms ease;
}
.p0-series-tab strong { font: 700 0.98rem/1.35 var(--wb-display); overflow-wrap: anywhere; }
.p0-series-tab small { color: var(--wb-dim); font-size: 0.78rem; }
.p0-series-tab.is-active { border-color: var(--wb-accent); background: var(--wb-accent-soft); }
.p0-series-tab:hover { border-color: var(--wb-line-strong); }
.p0-series-detail { min-width: 0; padding: clamp(16px, 2.4vw, 26px); border-radius: 12px; }
.p0-detail-cover { display: grid; place-items: center; overflow: hidden; width: 100%; max-height: 220px; aspect-ratio: 4.2; margin-bottom: 16px; border: 1px solid var(--wb-glass-line); border-radius: 10px; background: linear-gradient(145deg, var(--wb-raised), var(--wb-cyan-soft)); color: var(--wb-cyan); }
.p0-detail-cover img { width: 100%; height: 100%; object-fit: cover; }
.p0-detail-cover svg { width: 36px; height: 36px; }
.p0-series-detail h2 { margin: 0 0 8px; font: 700 clamp(1.35rem, 2.4vw, 1.9rem)/1.3 var(--wb-display); overflow-wrap: anywhere; }
.p0-detail-desc { margin: 0 0 10px; color: var(--wb-muted); font-size: 0.94rem; line-height: 1.7; }
.p0-detail-count { margin: 0 0 14px; color: var(--wb-accent); font: 650 0.82rem/1.4 var(--wb-mono); }
.p0-article-list { display: grid; gap: 8px; margin: 0; padding: 0; list-style: none; }
.p0-article-link {
    display: flex;
    align-items: center;
    gap: 12px;
    min-height: 56px;
    padding: 10px 12px;
    border: 1px solid var(--wb-line);
    border-radius: 9px;
    color: var(--wb-text);
    background: var(--wb-glass);
    transition: border-color 160ms ease, background-color 160ms ease;
}
.p0-article-link:hover { border-color: var(--wb-accent); background: var(--wb-hover); color: var(--wb-accent); }
.p0-article-link svg { width: 16px; height: 16px; flex: none; color: var(--wb-accent); }
.p0-order { flex: none; font: 700 0.88rem/1 var(--wb-mono); color: var(--wb-accent); }
.p0-article-text { display: grid; min-width: 0; gap: 2px; flex: 1; }
.p0-article-text strong { font-size: 0.94rem; overflow-wrap: anywhere; }
.p0-article-text small { color: var(--wb-dim); font-size: 0.74rem; }
.p0-loading { display: grid; gap: 10px; padding-block: 10px; }
.p0-loading-line { height: 14px; border-radius: 6px; }
.p0-loading-line--short { width: 40%; }

@media (max-width: 860px) {
    .p0-series-layout { grid-template-columns: minmax(0, 1fr); }
    .p0-series-nav { grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); }
}
</style>
