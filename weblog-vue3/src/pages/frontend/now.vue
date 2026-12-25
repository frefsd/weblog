<script setup>
import { computed, onBeforeUnmount, onMounted, shallowRef } from 'vue'
import PublicLayout from '@/layouts/PublicLayout.vue'
import P0SectionState from './components/P0SectionState.vue'
import { getNowEntries } from '@/api/frontend/now'
import { useP0Resource } from '@/composables/p0Data'

const nowResource = useP0Resource(getNowEntries)
const activeCategory = shallowRef('全部')
const categories = computed(() => ['全部', ...new Set(nowResource.items.map(entry => entry.category).filter(Boolean))])
const visibleEntries = computed(() => activeCategory.value === '全部'
    ? nowResource.items
    : nowResource.items.filter(entry => entry.category === activeCategory.value))

function formatDate(value) {
    return String(value ?? '').slice(0, 10)
}

onMounted(() => nowResource.load())
onBeforeUnmount(() => nowResource.cancel())
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page p0-page">
            <header class="wb-page-heading">
                <div>
                    <span class="p0-kicker">OBSERVATION LOG / NOW</span>
                    <h1 class="wb-section-title">观测日志 · Now</h1>
                    <p class="p0-lead">最近在读、在折腾、在踩坑的碎片记录，按时间倒序排列。</p>
                </div>
                <RouterLink to="/" class="wb-action">返回首页</RouterLink>
            </header>

            <div v-if="state === 'ready' && categories.length > 1" class="p0-filters" role="group" aria-label="按类别筛选">
                <button
                    v-for="category in categories"
                    :key="category"
                    type="button"
                    class="wb-chip"
                    :class="{ 'is-active': activeCategory === category }"
                    @click="activeCategory = category"
                >{{ category }}</button>
            </div>

            <P0SectionState :state="nowResource.state" :empty="nowResource.state === 'ready' && !visibleEntries.length" empty-text="暂无观测日志" failed-text="观测日志加载失败，请稍后重试。" :rows="4" @retry="nowResource.load" />
            <ol v-if="nowResource.state === 'ready' && visibleEntries.length" class="p0-timeline">
                <li v-for="entry in visibleEntries" :key="entry.id" class="wb-panel p0-entry">
                    <div class="p0-entry-meta">
                        <span class="p0-tag">{{ entry.category || '随笔' }}</span>
                        <time v-if="entry.createTime" :datetime="formatDate(entry.createTime)">{{ formatDate(entry.createTime) }}</time>
                    </div>
                    <p class="p0-entry-content">{{ entry.content }}</p>
                </li>
            </ol>
            <p v-else-if="nowResource.state === 'ready' && !visibleEntries.length" class="wb-panel wb-state">该类别下暂无日志</p>
        </main>
    </PublicLayout>
</template>

<style scoped>
.p0-page { min-width: 0; }
.p0-kicker { display: inline-block; margin-bottom: 6px; color: var(--wb-dim); font: 650 0.72rem/1.2 var(--wb-mono); letter-spacing: 0.14em; }
.p0-lead { margin: 10px 0 0; color: var(--wb-muted); font-size: 0.94rem; }
.p0-filters { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 18px; }
.p0-filters .wb-chip.is-active { border-color: var(--wb-accent); background: var(--wb-accent-soft); color: var(--wb-accent); }
.p0-timeline { display: grid; gap: 14px; margin: 0; padding: 0; list-style: none; }
.p0-entry { position: relative; padding: clamp(16px, 2.2vw, 22px); border-radius: 12px; overflow: hidden; }
.p0-entry::before {
    content: "";
    position: absolute;
    inset: 0 0 auto;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--wb-accent) 18%, var(--wb-violet) 70%, transparent);
    opacity: 0.58;
}
.p0-entry-meta { display: flex; align-items: center; gap: 10px; color: var(--wb-dim); font-size: 0.8rem; font-variant-numeric: tabular-nums; }
.p0-tag {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 2px 9px;
    border: 1px solid var(--wb-glass-line);
    border-radius: 6px;
    background: var(--wb-accent-soft);
    color: var(--wb-accent);
    font: 650 0.74rem/1.2 var(--wb-mono);
}
.p0-entry-content { margin: 10px 0 0; color: var(--wb-text); font-size: 0.96rem; line-height: 1.8; white-space: pre-wrap; overflow-wrap: anywhere; }
</style>
