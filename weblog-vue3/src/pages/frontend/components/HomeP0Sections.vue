<script setup>
/**
 * 首页「星图 Projects / 观测日志 Now / 系列专栏 Series」三块科技卡片区。
 * 遵循视觉强度分层：与最新文章统一玻璃拟态 + 渐变描边，但更低亮度、不抢 Hero 与文章主视觉。
 * 所有正文均为普通 DOM，保证 SEO 预渲染首屏即可读到实质文本。
 */
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { ArrowRightIcon, ChevronRightIcon, CodeBracketIcon } from '@heroicons/vue/24/outline'
import { getProjects } from '@/api/frontend/project'
import { getNowEntries } from '@/api/frontend/now'
import { getSeriesList } from '@/api/frontend/series'
import { projectStatusLabel, useP0Resource } from '@/composables/p0Data'
import P0SectionState from './P0SectionState.vue'

const projects = useP0Resource(getProjects)
const nowEntries = useP0Resource(getNowEntries)
const series = useP0Resource(getSeriesList)

const previewProjects = computed(() => projects.items.slice(0, 3))
const previewNow = computed(() => nowEntries.items.slice(0, 4))
const previewSeries = computed(() => series.items.slice(0, 3))

function statusLabel(project) {
    return projectStatusLabel(project.status)
}

function formatDate(value) {
    return String(value ?? '').slice(0, 10)
}

onMounted(() => {
    projects.load()
    nowEntries.load()
    series.load()
})
onBeforeUnmount(() => {
    projects.cancel()
    nowEntries.cancel()
    series.cancel()
})
</script>

<template>
    <div class="home-p0" aria-label="星图、观测日志与系列专栏">
        <!-- 星图 Projects -->
        <section class="p0-section" aria-labelledby="home-projects-heading">
            <header class="p0-head">
                <div>
                    <span class="p0-kicker">STAR MAP</span>
                    <h2 id="home-projects-heading" class="wb-section-title">星图 · 项目</h2>
                </div>
                <RouterLink to="/projects" class="p0-more">全部项目 <ChevronRightIcon aria-hidden="true" /></RouterLink>
            </header>
            <P0SectionState :state="projects.state" :empty="projects.state === 'ready' && !previewProjects.length" empty-text="暂未收录星图项目" :rows="3" @retry="projects.load" />
            <div v-if="projects.state === 'ready' && previewProjects.length" class="p0-grid p0-grid--three">
                <article v-for="project in previewProjects" :key="project.id" class="wb-panel p0-card p0-project-card">
                    <div class="p0-card-top">
                        <span class="p0-tag">{{ statusLabel(project) }}</span>
                        <a
                            v-if="project.githubUrl"
                            :href="project.githubUrl"
                            target="_blank"
                            rel="noopener noreferrer"
                            class="p0-icon-link"
                            :aria-label="`${project.name} GitHub 仓库`"
                        ><ArrowRightIcon aria-hidden="true" /></a>
                    </div>
                    <h3>{{ project.name }}</h3>
                    <p v-if="project.description" class="p0-desc">{{ project.description }}</p>
                    <div v-if="project.techStack?.length" class="p0-chips">
                        <span v-for="tech in project.techStack" :key="tech" class="p0-chip">{{ tech }}</span>
                    </div>
                </article>
            </div>
        </section>

        <!-- 观测日志 Now -->
        <section class="p0-section" aria-labelledby="home-now-heading">
            <header class="p0-head">
                <div>
                    <span class="p0-kicker">OBSERVATION LOG</span>
                    <h2 id="home-now-heading" class="wb-section-title">观测日志 · Now</h2>
                </div>
                <RouterLink to="/now" class="p0-more">更多动态 <ChevronRightIcon aria-hidden="true" /></RouterLink>
            </header>
            <P0SectionState :state="nowEntries.state" :empty="nowEntries.state === 'ready' && !previewNow.length" empty-text="暂无观测日志" :rows="2" @retry="nowEntries.load" />
            <div v-if="nowEntries.state === 'ready' && previewNow.length" class="p0-grid p0-grid--two">
                <article v-for="entry in previewNow" :key="entry.id" class="wb-panel p0-card p0-now-card">
                    <div class="p0-now-meta">
                        <span class="p0-tag p0-tag--muted">{{ entry.category || '随笔' }}</span>
                        <time v-if="entry.createTime" :datetime="formatDate(entry.createTime)">{{ formatDate(entry.createTime) }}</time>
                    </div>
                    <p class="p0-now-content">{{ entry.content }}</p>
                </article>
            </div>
        </section>

        <!-- 系列专栏 Series -->
        <section class="p0-section" aria-labelledby="home-series-heading">
            <header class="p0-head">
                <div>
                    <span class="p0-kicker">LEARNING PATH</span>
                    <h2 id="home-series-heading" class="wb-section-title">系列专栏</h2>
                </div>
                <RouterLink to="/series" class="p0-more">全部系列 <ChevronRightIcon aria-hidden="true" /></RouterLink>
            </header>
            <P0SectionState :state="series.state" :empty="series.state === 'ready' && !previewSeries.length" empty-text="暂未开放系列专栏" :rows="3" @retry="series.load" />
            <div v-if="series.state === 'ready' && previewSeries.length" class="p0-grid p0-grid--three">
                <article v-for="item in previewSeries" :key="item.id" class="wb-panel p0-card p0-series-card">
                    <div class="p0-series-cover">
                        <img v-if="item.cover" :src="item.cover" alt="" loading="lazy" decoding="async" />
                        <CodeBracketIcon v-else aria-hidden="true" />
                    </div>
                    <div class="p0-series-body">
                        <h3>{{ item.name }}</h3>
                        <p v-if="item.description" class="p0-desc">{{ item.description }}</p>
                        <span class="p0-series-count">{{ item.articleCount ?? 0 }} 篇文章</span>
                    </div>
                </article>
            </div>
        </section>
    </div>
</template>

<style scoped>
.home-p0 { display: grid; gap: clamp(34px, 5vw, 62px); margin-top: clamp(36px, 5vw, 64px); }
.p0-section { min-width: 0; }
.p0-head {
    display: flex;
    align-items: end;
    justify-content: space-between;
    gap: 14px;
    flex-wrap: wrap;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 1px solid var(--wb-line);
}
.p0-kicker {
    display: inline-block;
    margin-bottom: 6px;
    color: var(--wb-dim);
    font: 650 0.72rem/1.2 var(--wb-mono);
    letter-spacing: 0.14em;
}
.p0-more {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 44px;
    color: var(--wb-accent);
    font: 650 0.9rem/1.2 var(--wb-display);
    white-space: nowrap;
}
.p0-more svg { width: 15px; height: 15px; }
.p0-more:hover { text-decoration: underline; text-underline-offset: 4px; }
.p0-grid { display: grid; gap: 14px; }
.p0-grid--three { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.p0-grid--two { grid-template-columns: repeat(2, minmax(0, 1fr)); }

.p0-card {
    position: relative;
    display: grid;
    align-content: start;
    gap: 10px;
    min-width: 0;
    padding: 18px;
    border-radius: 12px;
    overflow: hidden;
    transition: border-color 180ms ease, transform 180ms ease, box-shadow 180ms ease;
}
.p0-card::before {
    content: "";
    position: absolute;
    inset: 0 0 auto;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--wb-accent) 28%, var(--wb-violet) 72%, transparent);
    opacity: 0.6;
}
.p0-card:hover { border-color: var(--wb-line-strong); transform: translateY(-2px); box-shadow: var(--wb-shadow); }
.p0-card h3 { margin: 0; font: 700 1.12rem/1.35 var(--wb-display); overflow-wrap: anywhere; }
.p0-desc {
    margin: 0;
    color: var(--wb-muted);
    font-size: 0.88rem;
    line-height: 1.62;
    display: -webkit-box;
    overflow: hidden;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
}
.p0-card-top,
.p0-now-meta { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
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
.p0-tag--muted { background: var(--wb-raised); color: var(--wb-muted); }
.p0-icon-link {
    display: grid;
    width: 44px;
    height: 44px;
    flex: none;
    place-items: center;
    border-radius: 8px;
    color: var(--wb-muted);
    margin: -9px -10px -9px 0;
}
.p0-icon-link:hover { color: var(--wb-accent); background: var(--wb-accent-soft); }
.p0-icon-link svg { width: 16px; height: 16px; }
.p0-chips { display: flex; flex-wrap: wrap; gap: 5px; }
.p0-chip {
    padding: 2px 7px;
    border: 1px solid var(--wb-line);
    border-radius: 5px;
    color: var(--wb-dim);
    font: 550 0.74rem/1.35 var(--wb-mono);
}
.p0-now-meta { color: var(--wb-dim); font-size: 0.76rem; font-variant-numeric: tabular-nums; }
.p0-now-content { margin: 0; color: var(--wb-text); font-size: 0.92rem; line-height: 1.7; overflow-wrap: anywhere; }
.p0-series-card { grid-template-columns: 78px minmax(0, 1fr); gap: 14px; align-items: center; padding: 14px; }
.p0-series-cover {
    display: grid;
    place-items: center;
    overflow: hidden;
    width: 78px;
    aspect-ratio: 1;
    border: 1px solid var(--wb-glass-line);
    border-radius: 9px;
    background: linear-gradient(145deg, var(--wb-raised), var(--wb-cyan-soft));
    color: var(--wb-cyan);
}
.p0-series-cover img { width: 100%; height: 100%; object-fit: cover; }
.p0-series-cover svg { width: 22px; height: 22px; }
.p0-series-body { display: grid; gap: 5px; min-width: 0; }
.p0-series-count { color: var(--wb-accent); font-size: 0.76rem; font-weight: 650; }

@media (max-width: 900px) {
    .p0-grid--three { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 620px) {
    .p0-grid--three,
    .p0-grid--two { grid-template-columns: minmax(0, 1fr); }
}
@media (prefers-reduced-motion: reduce) {
    .p0-card { transition: none; }
    .p0-card:hover { transform: none; }
}
</style>
