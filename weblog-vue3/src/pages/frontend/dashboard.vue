<script setup>
/**
 * 前台脱敏观测台：只渲染后端聚合结果（总数 / 月度 PV / Top5 / 地区分布），
 * 绝不请求或展示 IP、访客标识等明细。中等科技风，空态/失败态/重试齐全。
 */
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import * as echarts from 'echarts'
import { ArrowTopRightOnSquareIcon, ChartBarIcon, EyeIcon, GlobeAltIcon, SparklesIcon } from '@heroicons/vue/24/outline'
import PublicLayout from '@/layouts/PublicLayout.vue'
import { getPublicDashboard } from '@/api/frontend/dashboard'
import { useTheme } from '@/composables/theme'

const { isDark } = useTheme()
const state = shallowRef('loading')
const data = shallowRef(null)
const chartHost = ref(null)
let chart = null
let resizeObserver = null

const monthlyPv = computed(() => data.value?.monthlyPv ?? [])
const topArticles = computed(() => (data.value?.topArticles ?? []).slice(0, 5))
const regions = computed(() => data.value?.regionDistribution ?? [])
const maxRegion = computed(() => Math.max(1, ...regions.value.map(item => Number(item.count) || 0)))

function formatNumber(value) {
    return Number(value ?? 0).toLocaleString('zh-CN')
}

function formatDate(value) {
    return String(value ?? '').slice(0, 10)
}

function renderChart() {
    const el = chartHost.value
    if (!el?.clientWidth || !monthlyPv.value.length) return
    const styles = getComputedStyle(el)
    const token = (name) => styles.getPropertyValue('--wb-' + name).trim()
    const text = token('text')
    const muted = token('muted')
    const line = token('line')
    const accent = token('accent')
    const cyan = token('cyan')

    chart ??= echarts.init(el)
    chart.setOption({
        backgroundColor: 'transparent',
        animation: !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
        animationDuration: 420,
        grid: { left: 12, right: 16, top: 28, bottom: 10, containLabel: true },
        tooltip: {
            trigger: 'axis',
            confine: true,
            backgroundColor: token('raised'),
            borderColor: line,
            textStyle: { color: text },
            valueFormatter: (v) => `${formatNumber(v)} PV`,
        },
        xAxis: {
            type: 'category',
            boundaryGap: false,
            data: monthlyPv.value.map(item => item.month),
            axisLine: { lineStyle: { color: line } },
            axisTick: { show: false },
            axisLabel: { color: muted, fontSize: 11, hideOverlap: true },
        },
        yAxis: {
            type: 'value',
            minInterval: 1,
            splitLine: { lineStyle: { color: line, type: 'dashed' } },
            axisLabel: { color: muted, fontSize: 11 },
        },
        series: [{
            name: '月度 PV',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 6,
            showSymbol: monthlyPv.value.length <= 12,
            data: monthlyPv.value.map(item => Number(item.pv) || 0),
            lineStyle: { width: 2.5, color: accent },
            itemStyle: { color: accent },
            areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: cyan },
                    { offset: 1, color: 'transparent' },
                ]),
                opacity: 0.24,
            },
        }],
    }, true)
}

function disposeChart() {
    resizeObserver?.disconnect()
    resizeObserver = null
    chart?.dispose()
    chart = null
}

async function load() {
    state.value = 'loading'
    try {
        const response = await getPublicDashboard()
        if (!response?.success) {
            state.value = 'failed'
            return
        }
        data.value = response.data ?? null
        state.value = 'ready'
        requestAnimationFrame(renderChart)
    } catch {
        state.value = 'failed'
    }
}

watch(isDark, () => requestAnimationFrame(renderChart))
watch(() => data.value?.monthlyPv, () => requestAnimationFrame(renderChart))

onMounted(() => {
    resizeObserver = new ResizeObserver(() => chart?.resize())
    if (chartHost.value) resizeObserver.observe(chartHost.value)
    load()
})
onBeforeUnmount(disposeChart)
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page dashboard-page">
            <header class="wb-page-heading">
                <div>
                    <span class="p0-kicker">TELEMETRY / ANONYMIZED</span>
                    <h1 class="wb-section-title">观测台</h1>
                    <p class="dashboard-lead">仅展示脱敏聚合数据：阅读量、月度 PV、热门文章与访客地区分布，不采集或展示个人 IP。</p>
                </div>
                <RouterLink to="/" class="wb-action">返回首页</RouterLink>
            </header>

            <div v-if="state === 'loading'" class="dashboard-skeletons" aria-busy="true" aria-label="正在加载观测台数据">
                <div v-for="index in 4" :key="index" class="wb-panel dashboard-skeleton-card"><span class="skeleton"></span></div>
                <div class="wb-panel dashboard-skeleton-chart"><span class="skeleton"></span></div>
            </div>
            <div v-else-if="state === 'failed'" class="wb-panel wb-state" role="status">
                <p>观测台数据加载失败，请稍后重试。</p>
                <button type="button" class="wb-action" @click="load">重新加载</button>
            </div>
            <template v-else>
                <div class="dashboard-metrics">
                    <article class="wb-panel metric-card">
                        <div class="metric-head"><EyeIcon aria-hidden="true" /><span>文章总阅读</span></div>
                        <strong>{{ formatNumber(data?.totalReads) }}</strong>
                        <small>全部未删除文章累计</small>
                    </article>
                    <article class="wb-panel metric-card">
                        <div class="metric-head"><ChartBarIcon aria-hidden="true" /><span>累计日 PV</span></div>
                        <strong>{{ formatNumber(data?.totalPv) }}</strong>
                        <small>近 12 个月统计之和</small>
                    </article>
                    <article class="wb-panel metric-card">
                        <div class="metric-head"><SparklesIcon aria-hidden="true" /><span>热门文章</span></div>
                        <strong>{{ topArticles.length }}</strong>
                        <small>按阅读量排序前 5</small>
                    </article>
                    <article class="wb-panel metric-card">
                        <div class="metric-head"><GlobeAltIcon aria-hidden="true" /><span>覆盖地区</span></div>
                        <strong>{{ regions.length }}</strong>
                        <small>仅地区聚合，无 IP 明细</small>
                    </article>
                </div>

                <section class="wb-panel dashboard-chart-card" aria-labelledby="pv-chart-heading">
                    <header>
                        <h2 id="pv-chart-heading">月度 PV 趋势</h2>
                        <span>最近 12 个月</span>
                    </header>
                    <div v-if="monthlyPv.length" ref="chartHost" class="dashboard-chart" role="img" aria-label="最近 12 个月 PV 趋势"></div>
                    <p v-else class="wb-state">暂无 PV 数据</p>
                </section>

                <div class="dashboard-detail-grid">
                    <section class="wb-panel dashboard-list-card" aria-labelledby="top-articles-heading">
                        <header><h2 id="top-articles-heading">热门文章 Top 5</h2></header>
                        <p v-if="!topArticles.length" class="wb-state">暂无文章数据</p>
                        <ol v-else class="top-list">
                            <li v-for="(article, index) in topArticles" :key="article.articleId">
                                <RouterLink :to="{ name: 'ArticleDetail', params: { id: article.articleId } }" class="top-link">
                                    <span class="top-rank">{{ String(index + 1).padStart(2, '0') }}</span>
                                    <span class="top-text">
                                        <strong>{{ article.title }}</strong>
                                        <small>{{ formatNumber(article.readNum) }} 次阅读 · {{ formatDate(article.createTime) }}</small>
                                    </span>
                                    <ArrowTopRightOnSquareIcon aria-hidden="true" />
                                </RouterLink>
                            </li>
                        </ol>
                    </section>

                    <section class="wb-panel dashboard-list-card" aria-labelledby="regions-heading">
                        <header><h2 id="regions-heading">访客地区分布</h2><span>脱敏聚合</span></header>
                        <p v-if="!regions.length" class="wb-state">暂无地区数据</p>
                        <ul v-else class="region-list">
                            <li v-for="region in regions" :key="region.region">
                                <div class="region-label">
                                    <span>{{ region.region }}</span>
                                    <strong>{{ formatNumber(region.count) }}</strong>
                                </div>
                                <div class="region-bar"><span :style="{ width: `${Math.max(4, Math.round((Number(region.count) || 0) / maxRegion * 100))}%` }"></span></div>
                            </li>
                        </ul>
                    </section>
                </div>
            </template>
        </main>
    </PublicLayout>
</template>

<style scoped>
.dashboard-page { min-width: 0; }
.p0-kicker { display: inline-block; margin-bottom: 6px; color: var(--wb-dim); font: 650 0.72rem/1.2 var(--wb-mono); letter-spacing: 0.14em; }
.dashboard-lead { margin: 10px 0 0; color: var(--wb-muted); font-size: 0.94rem; }
.dashboard-skeletons { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.dashboard-skeleton-card { min-height: 110px; padding: 18px; }
.dashboard-skeleton-card span,
.dashboard-skeleton-chart span { display: block; height: 100%; border-radius: 8px; }
.dashboard-skeleton-chart { grid-column: 1 / -1; min-height: 260px; padding: 18px; }
.dashboard-metrics { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.metric-card {
    position: relative;
    display: grid;
    align-content: start;
    gap: 6px;
    padding: 18px;
    border-radius: 12px;
    overflow: hidden;
}
.metric-card::before {
    content: "";
    position: absolute;
    inset: 0 0 auto;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--wb-accent) 26%, var(--wb-violet) 74%, transparent);
    opacity: 0.6;
}
.metric-head { display: flex; align-items: center; gap: 7px; color: var(--wb-muted); font-size: 0.84rem; font-weight: 650; }
.metric-head svg { width: 16px; height: 16px; color: var(--wb-accent); }
.metric-card strong { font: 700 clamp(1.6rem, 2.6vw, 2.2rem)/1.15 var(--wb-display); font-variant-numeric: tabular-nums; }
.metric-card small { color: var(--wb-dim); font-size: 0.76rem; }
.dashboard-chart-card,
.dashboard-list-card { margin-top: 16px; padding: clamp(16px, 2.2vw, 22px); border-radius: 12px; min-width: 0; }
.dashboard-chart-card header,
.dashboard-list-card header { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 12px; }
.dashboard-chart-card h2,
.dashboard-list-card h2 { margin: 0; font: 700 1.1rem/1.35 var(--wb-display); }
.dashboard-chart-card header span,
.dashboard-list-card header span { color: var(--wb-dim); font-size: 0.78rem; }
.dashboard-chart { width: 100%; height: clamp(220px, 26vw, 320px); }
.dashboard-detail-grid { display: grid; grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr); gap: 16px; }
.dashboard-detail-grid > .dashboard-list-card { margin-top: 16px; }
.top-list,
.region-list { display: grid; gap: 8px; margin: 0; padding: 0; list-style: none; }
.top-link {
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
.top-link:hover { border-color: var(--wb-accent); background: var(--wb-hover); color: var(--wb-accent); }
.top-link svg { width: 15px; height: 15px; flex: none; color: var(--wb-accent); }
.top-rank { flex: none; font: 700 0.88rem/1 var(--wb-mono); color: var(--wb-accent); }
.top-text { display: grid; min-width: 0; gap: 2px; flex: 1; }
.top-text strong { font-size: 0.92rem; overflow-wrap: anywhere; }
.top-text small { color: var(--wb-dim); font-size: 0.76rem; font-variant-numeric: tabular-nums; }
.region-list { gap: 12px; }
.region-label { display: flex; justify-content: space-between; gap: 10px; color: var(--wb-muted); font-size: 0.86rem; }
.region-label strong { color: var(--wb-text); font-variant-numeric: tabular-nums; }
.region-bar { height: 7px; margin-top: 5px; border-radius: 4px; background: var(--wb-raised); overflow: hidden; }
.region-bar span { display: block; height: 100%; border-radius: 4px; background: linear-gradient(90deg, var(--wb-accent), var(--wb-cyan)); }
@media (max-width: 980px) {
    .dashboard-metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    .dashboard-detail-grid { grid-template-columns: minmax(0, 1fr); }
}
@media (max-width: 560px) {
    .dashboard-metrics { grid-template-columns: minmax(0, 1fr); }
}
</style>
