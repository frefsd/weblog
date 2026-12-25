<script setup>
import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { ArrowLeftIcon, ArrowRightIcon, CalendarDaysIcon, EyeIcon, FolderIcon } from '@heroicons/vue/24/outline'
import { useRoute } from 'vue-router'
import PublicLayout from '@/layouts/PublicLayout.vue'
import UserInfoCard from '@/components/UserInfoCard.vue'
import SkeletonArticleDetail from '@/components/SkeletonArticleDetail.vue'
import ArticleBody from './components/ArticleBody.vue'
import ReadingProgress from './components/ReadingProgress.vue'
import GiscusComments from './components/GiscusComments.vue'
import ReadingListButton from './components/ReadingListButton.vue'
import TopicLinks from './components/TopicLinks.vue'
import { getArticleDetail } from '@/api/frontend/article'
import { getCategories } from '@/api/frontend/category'
import { getTags } from '@/api/frontend/tag'
import { getSeriesDetail, getSeriesList } from '@/api/frontend/series'
import { applyArticleSeo } from '@/composables/seo'

const route = useRoute()
const articleId = computed(() => route.params.id)
const articleElement = ref(null)
const state = shallowRef('loading')
const article = shallowRef(null)
const categories = shallowRef([])
const tags = shallowRef([])
const seriesList = shallowRef([])
const seriesContext = shallowRef(null)
const relatedArticles = computed(() => [
    { label: '上一篇', icon: ArrowLeftIcon, article: article.value?.preArticle },
    { label: '下一篇', icon: ArrowRightIcon, article: article.value?.nextArticle },
].filter(item => item.article?.id))

let loadToken = 0

async function loadArticle() {
    const token = ++loadToken
    const id = articleId.value
    if (typeof id !== 'string' || !/^\d+$/.test(id)) {
        state.value = 'missing'
        return
    }

    state.value = 'loading'
    try {
        const response = await getArticleDetail(id)
        if (token !== loadToken) return
        article.value = response.success ? response.data : null
        state.value = article.value ? 'ready' : 'missing'
        if (article.value) applyArticleSeo(article.value)
    } catch {
        if (token !== loadToken) return
        state.value = 'failed'
    }
}

watch(articleId, loadArticle, { immediate: true })
// 离开详情后，旧请求不能覆盖新页面的标题和 canonical。
onBeforeUnmount(() => { loadToken += 1 })

getCategories().then(response => { if (response.success) categories.value = response.data ?? [] }).catch(() => {})
getTags().then(response => { if (response.success) tags.value = response.data ?? [] }).catch(() => {})

/** 通过前台契约 /series/list + /series/detail 反查当前文章所属系列及序号，展示「本系列第 N/M 篇」 */
async function loadSeriesContext(id, token) {
    seriesContext.value = null
    try {
        const listResponse = await getSeriesList()
        if (token !== loadToken || !listResponse?.success) return
        const series = listResponse.data ?? []
        seriesList.value = series
        for (const item of series) {
            const detailResponse = await getSeriesDetail(item.id)
            if (token !== loadToken) return
            if (!detailResponse?.success) continue
            const articles = detailResponse.data?.articles ?? []
            const index = articles.findIndex(entry => String(entry.articleId) === String(id))
            if (index < 0) continue
            const ordered = articles.map((entry, i) => ({
                ...entry,
                order: entry.seriesOrder != null ? entry.seriesOrder : i + 1,
                position: i + 1,
            })).sort((a, b) => a.order - b.order || a.position - b.position)
            const current = ordered.find(entry => String(entry.articleId) === String(id))
            seriesContext.value = {
                series: detailResponse.data.series ?? item,
                index: current?.position ?? index + 1,
                total: ordered.length,
            }
            return
        }
    } catch {
        // 系列信息为增强展示，失败不影响文章正文
    }
}

watch(articleId, (id) => {
    const token = loadToken
    if (typeof id === 'string' && /^\d+$/.test(id)) loadSeriesContext(id, token)
}, { immediate: true })
</script>

<template>
    <PublicLayout>
        <ReadingProgress v-if="state === 'ready'" :target="articleElement" />
        <main class="site-width site-page reading-page" :aria-busy="state === 'loading'">
            <nav class="reading-nav" aria-label="面包屑">
                <RouterLink to="/"><ArrowLeftIcon aria-hidden="true" /> 文章列表</RouterLink>
            </nav>

            <SkeletonArticleDetail v-if="state === 'loading'" />
            <div v-else-if="state !== 'ready'" class="wb-panel wb-state" role="status">
                <p>{{ state === 'missing' ? '这篇文章不存在或已删除。' : '文章加载失败，请稍后重试。' }}</p>
                <button v-if="state === 'failed'" type="button" class="wb-action" @click="loadArticle">重新加载</button>
                <RouterLink v-else to="/" class="wb-action">返回首页</RouterLink>
            </div>

            <template v-else>
                <article ref="articleElement" class="reading-article">
                    <header class="reading-heading">
                        <RouterLink
                            v-if="article.categoryId"
                            class="reading-category"
                            :to="{ path: '/category/list', query: { id: article.categoryId, name: article.categoryName } }"
                        ><FolderIcon aria-hidden="true" /> {{ article.categoryName }}</RouterLink>
                        <h1>{{ article.title }}</h1>
                        <RouterLink
                            v-if="seriesContext"
                            :to="{ path: '/series', query: { id: seriesContext.series.id } }"
                            class="reading-series"
                        >
                            <span class="reading-series-dot" aria-hidden="true"></span>
                            {{ seriesContext.series.name }} · 本系列第 {{ seriesContext.index }}/{{ seriesContext.total }} 篇
                        </RouterLink>
                        <div class="reading-actions">
                            <ReadingListButton :article="article" />
                        </div>
                        <div class="reading-meta">
                            <span v-if="article.updateTime"><CalendarDaysIcon aria-hidden="true" /> 更新于 {{ article.updateTime }}</span>
                            <span v-if="article.readNum != null"><EyeIcon aria-hidden="true" /> {{ article.readNum }} 次阅读</span>
                        </div>
                    </header>
                    <ArticleBody :content="article.content || ''" />
                    <div v-if="article.tags?.length" class="reading-tags">
                        <RouterLink v-for="tag in article.tags" :key="tag.id" :to="{ path: '/tag/list', query: { id: tag.id, name: tag.name } }" class="wb-chip"># {{ tag.name }}</RouterLink>
                    </div>
                    <GiscusComments />
                </article>

                <nav v-if="relatedArticles.length" class="related-articles" aria-label="相邻文章">
                    <RouterLink v-for="item in relatedArticles" :key="item.label" :to="{ name: 'ArticleDetail', params: { id: item.article.id } }" class="adjacent-article">
                        <span><component :is="item.icon" aria-hidden="true" /> {{ item.label }}</span>
                        <strong>{{ item.article.title }}</strong>
                    </RouterLink>
                </nav>
            </template>

            <aside class="reading-extras" aria-label="作者与主题">
                <UserInfoCard />
                <TopicLinks title="分类" path="/category" :entries="categories" />
                <TopicLinks title="标签" path="/tag" :entries="tags" />
            </aside>
        </main>
    </PublicLayout>
</template>

<style scoped>
.reading-page { max-width: 810px; }
.reading-article { min-width: 0; }
.reading-nav { margin-bottom: clamp(17px, 3vw, 28px); color: var(--wb-dim); font-size: 0.88rem; }
.reading-heading {
    position: relative;
}
.reading-heading::before {
    content: "";
    position: absolute;
    inset: -28px -28px auto;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--wb-glass-line) 18%, var(--wb-glass-line) 82%, transparent);
}
.reading-heading::after {
    content: "";
    position: absolute;
    inset: -14px -28px 0;
    z-index: -1;
    pointer-events: none;
    border-radius: var(--wb-radius);
    background: radial-gradient(ellipse 70% 70% at 18% 0%, var(--wb-glow-a), transparent 72%);
}
.reading-nav a,
.reading-category,
.reading-meta span,
.adjacent-article span { display: inline-flex; align-items: center; gap: 7px; }
.reading-nav a { min-height: 44px; transition: color 150ms ease; }
.reading-nav a:hover,
.reading-category,
.reading-series { color: var(--wb-accent); }
.reading-series {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    width: fit-content;
    min-height: 44px;
    margin-bottom: 6px;
    padding: 4px 12px;
    border: 1px solid var(--wb-glass-line);
    border-radius: 8px;
    background: var(--wb-glass);
    font: 650 0.86rem/1.35 var(--wb-mono);
    transition: border-color 160ms ease, background-color 160ms ease;
}
.reading-series:hover { border-color: var(--wb-accent); background: var(--wb-accent-soft); text-decoration: none; }
.reading-series-dot { width: 7px; height: 7px; flex: none; border-radius: 50%; background: var(--wb-accent); box-shadow: 0 0 10px var(--wb-accent); }
.reading-category { min-height: 44px; font-size: 0.88rem; font-weight: 650; }
.reading-category:hover { text-decoration: underline; text-underline-offset: 4px; }

.reading-nav svg,
.reading-meta svg,
.reading-category svg,
.adjacent-article svg { width: 16px; height: 16px; flex: none; }

.reading-heading { padding-bottom: clamp(16px, 3vw, 29px); border-bottom: 1px solid var(--wb-line); }
.reading-heading h1 {
    margin: 7px 0 14px;
    font: 700 clamp(2.05rem, 5.2vw, 3.95rem)/1.13 var(--wb-display);
    letter-spacing: -0.025em;
    overflow-wrap: anywhere;
}

.reading-meta { display: flex; flex-wrap: wrap; gap: 6px 20px; color: var(--wb-dim); font-size: 0.85rem; font-variant-numeric: tabular-nums; }
.reading-actions { margin: 8px 0 10px; }
.reading-tags { display: flex; flex-wrap: wrap; gap: 7px; padding-block: 16px; border-top: 1px solid var(--wb-line); }
.related-articles { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 27px; margin-top: 18px; }
.adjacent-article {
    display: grid;
    min-height: 75px;
    align-content: center;
    gap: 4px;
    padding: 13px 16px;
    border-block: 1px solid var(--wb-line);
    border-radius: var(--wb-radius);
    background: var(--wb-glass);
    overflow-wrap: anywhere;
    transition: color 150ms ease, border-color 150ms ease, transform 150ms ease, box-shadow 150ms ease;
}
.adjacent-article:hover,
.adjacent-article:focus-visible {
    border-color: var(--wb-line-strong);
    transform: translateY(-2px);
    box-shadow: 0 6px 20px rgba(2, 7, 16, 0.35);
}

.adjacent-article span { color: var(--wb-dim); font-size: 0.8rem; }
.adjacent-article strong { font: 700 clamp(1rem, 1.8vw, 1.32rem)/1.4 var(--wb-display); }
.adjacent-article:hover,
.adjacent-article:focus-visible { color: var(--wb-accent); }
.reading-extras { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); align-items: start; gap: 14px; margin-top: clamp(24px, 5vw, 56px); }

@media (max-width: 660px) {
    .reading-heading::before { inset-inline: -12px; }
    .reading-heading::after { inset-inline: -12px; }
    .reading-extras { grid-template-columns: minmax(0, 1fr); }
}

@media (max-width: 480px) {
    .related-articles { grid-template-columns: minmax(0, 1fr); }
}

@media (pointer: coarse) {
    .reading-nav a,
    .reading-category { min-height: 44px; }
}
</style>
