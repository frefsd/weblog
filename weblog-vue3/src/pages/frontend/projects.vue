<script setup>
import { onBeforeUnmount, onMounted } from 'vue'
import { ArrowRightIcon } from '@heroicons/vue/24/outline'
import PublicLayout from '@/layouts/PublicLayout.vue'
import P0SectionState from './components/P0SectionState.vue'
import { getProjects } from '@/api/frontend/project'
import { projectStatusLabel, useP0Resource } from '@/composables/p0Data'

const projectResource = useP0Resource(getProjects)

function formatDate(value) {
    return String(value ?? '').slice(0, 10)
}

onMounted(() => projectResource.load())
onBeforeUnmount(() => projectResource.cancel())
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page p0-page">
            <header class="wb-page-heading">
                <div>
                    <span class="p0-kicker">STAR MAP / PROJECTS</span>
                    <h1 class="wb-section-title">星图 · 项目</h1>
                    <p class="p0-lead">正在构建与持续维护的项目坐标，记录从想法到落地的轨迹。</p>
                </div>
                <RouterLink to="/" class="wb-action">返回首页</RouterLink>
            </header>

            <P0SectionState :state="projectResource.state" :empty="projectResource.state === 'ready' && !projectResource.items.length" empty-text="暂未收录星图项目" failed-text="星图项目加载失败，请稍后重试。" :rows="3" @retry="projectResource.load" />
            <div v-if="projectResource.state === 'ready' && projectResource.items.length" class="p0-list">
                <article v-for="project in projectResource.items" :key="project.id" class="wb-panel p0-item">
                    <div v-if="project.cover" class="p0-item-cover">
                        <img :src="project.cover" alt="" loading="lazy" decoding="async" />
                    </div>
                    <div class="p0-item-body">
                        <div class="p0-item-head">
                            <h2>{{ project.name }}</h2>
                            <span class="p0-tag">{{ projectStatusLabel(project.status) }}</span>
                        </div>
                        <p v-if="project.description" class="p0-item-desc">{{ project.description }}</p>
                        <div v-if="project.techStack?.length" class="p0-chips">
                            <span v-for="tech in project.techStack" :key="tech" class="p0-chip">{{ tech }}</span>
                        </div>
                        <div class="p0-item-foot">
                            <time v-if="project.createTime" :datetime="formatDate(project.createTime)">{{ formatDate(project.createTime) }}</time>
                            <a v-if="project.githubUrl" :href="project.githubUrl" target="_blank" rel="noopener noreferrer" class="p0-repo-link">
                                查看源码 <ArrowRightIcon aria-hidden="true" />
                            </a>
                        </div>
                    </div>
                </article>
            </div>
        </main>
    </PublicLayout>
</template>

<style scoped>
.p0-page { min-width: 0; }
.p0-kicker { display: inline-block; margin-bottom: 6px; color: var(--wb-dim); font: 650 0.72rem/1.2 var(--wb-mono); letter-spacing: 0.14em; }
.p0-lead { margin: 10px 0 0; color: var(--wb-muted); font-size: 0.94rem; }
.p0-list { display: grid; gap: 16px; }
.p0-item {
    position: relative;
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 14px;
    padding: clamp(16px, 2.4vw, 24px);
    border-radius: 12px;
    overflow: hidden;
}
.p0-item::before {
    content: "";
    position: absolute;
    inset: 0 0 auto;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--wb-accent) 22%, var(--wb-violet) 76%, transparent);
    opacity: 0.62;
}
.p0-item-cover { overflow: hidden; aspect-ratio: 3.2; max-height: 240px; border: 1px solid var(--wb-glass-line); border-radius: 9px; background: var(--wb-raised); }
.p0-item-cover img { width: 100%; height: 100%; object-fit: cover; }
.p0-item-body { display: grid; align-content: start; gap: 10px; min-width: 0; }
.p0-item-head { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.p0-item-head h2 { margin: 0; font: 700 clamp(1.25rem, 2.2vw, 1.65rem)/1.25 var(--wb-display); overflow-wrap: anywhere; }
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
.p0-item-desc { margin: 0; color: var(--wb-muted); font-size: 0.94rem; line-height: 1.7; overflow-wrap: anywhere; }
.p0-chips { display: flex; flex-wrap: wrap; gap: 6px; }
.p0-chip { padding: 3px 8px; border: 1px solid var(--wb-line); border-radius: 5px; color: var(--wb-dim); font: 550 0.78rem/1.35 var(--wb-mono); }
.p0-item-foot { display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; color: var(--wb-dim); font-size: 0.8rem; font-variant-numeric: tabular-nums; }
.p0-repo-link { display: inline-flex; align-items: center; gap: 5px; min-height: 44px; color: var(--wb-accent); font-weight: 650; }
.p0-repo-link svg { width: 15px; height: 15px; }
.p0-repo-link:hover { text-decoration: underline; text-underline-offset: 4px; }
</style>
