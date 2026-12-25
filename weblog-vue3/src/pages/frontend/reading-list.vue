<script setup>
/**
 * 稍后读独立页：纯本地 localStorage，不请求后端。
 * 预渲染阶段列表为空并显示静态引导文案，不访问 localStorage；客户端挂载后读取。
 */
import { computed } from 'vue'
import { BookmarkIcon, TrashIcon } from '@heroicons/vue/24/outline'
import PublicLayout from '@/layouts/PublicLayout.vue'
import ReadingListButton from './components/ReadingListButton.vue'
import { useReadingList } from '@/composables/reading-list'

const { items, remove, clear } = useReadingList()
const date = (value) => String(value ?? '').slice(0, 10)
const articleLink = (id) => ({ name: 'ArticleDetail', params: { id } })
</script>

<template>
    <PublicLayout>
        <main class="site-width site-page reading-list-page">
            <header class="wb-page-heading">
                <div>
                    <span class="p0-kicker">LOCAL / BOOKMARKS</span>
                    <h1 class="wb-section-title">稍后读</h1>
                    <p class="reading-list-lead">仅保存在当前浏览器本地，不上传服务器。点击文章继续阅读，或随时移除。</p>
                </div>
                <button v-if="items.length" type="button" class="wb-action" @click="clear">
                    <TrashIcon aria-hidden="true" /> 清空列表
                </button>
            </header>

            <p class="site-count" role="status" aria-live="polite">共 {{ items.length }} 篇待读</p>

            <div v-if="!items.length" class="wb-panel wb-state reading-list-empty">
                <BookmarkIcon aria-hidden="true" />
                <p>暂无稍后读文章，在文章卡片或详情页点击「加入稍后读」即可收藏。</p>
                <RouterLink to="/" class="wb-action">浏览文章</RouterLink>
            </div>

            <ol v-else class="reading-list-items">
                <li v-for="item in items" :key="item.id" class="wb-panel reading-list-item">
                    <div v-if="item.titleImage" class="reading-list-cover">
                        <img :src="item.titleImage" alt="" loading="lazy" decoding="async" />
                    </div>
                    <div class="reading-list-body">
                        <div class="reading-list-meta">
                            <span v-if="item.categoryName" class="p0-tag">{{ item.categoryName }}</span>
                            <time v-if="item.createTime" :datetime="date(item.createTime)">{{ date(item.createTime) }}</time>
                        </div>
                        <h2><RouterLink :to="articleLink(item.id)">{{ item.title || `文章 #${item.id}` }}</RouterLink></h2>
                        <p v-if="item.description">{{ item.description }}</p>
                        <div class="reading-list-actions">
                            <RouterLink :to="articleLink(item.id)" class="wb-action">继续阅读</RouterLink>
                            <ReadingListButton :article="item" />
                        </div>
                    </div>
                </li>
            </ol>
        </main>
    </PublicLayout>
</template>

<style scoped>
.reading-list-page { min-width: 0; }
.p0-kicker { display: inline-block; margin-bottom: 6px; color: var(--wb-dim); font: 650 0.72rem/1.2 var(--wb-mono); letter-spacing: 0.14em; }
.reading-list-lead { margin: 10px 0 0; color: var(--wb-muted); font-size: 0.94rem; }
.reading-list-empty { gap: 12px; min-height: 200px; }
.reading-list-empty svg { width: 30px; height: 30px; color: var(--wb-accent); }
.reading-list-empty p { margin: 0; }
.reading-list-items { display: grid; gap: 14px; margin: 12px 0 0; padding: 0; list-style: none; }
.reading-list-item { display: grid; grid-template-columns: 150px minmax(0, 1fr); gap: 16px; padding: 16px; border-radius: 12px; }
.reading-list-cover { overflow: hidden; aspect-ratio: 1.5; border: 1px solid var(--wb-glass-line); border-radius: 9px; background: var(--wb-raised); }
.reading-list-cover img { width: 100%; height: 100%; object-fit: cover; }
.reading-list-body { display: grid; align-content: start; gap: 8px; min-width: 0; }
.reading-list-meta { display: flex; align-items: center; gap: 10px; color: var(--wb-dim); font-size: 0.78rem; }
.p0-tag { display: inline-flex; align-items: center; min-height: 26px; padding: 2px 9px; border: 1px solid var(--wb-glass-line); border-radius: 6px; background: var(--wb-accent-soft); color: var(--wb-accent); font: 650 0.74rem/1.2 var(--wb-mono); }
.reading-list-body h2 { margin: 0; font: 700 clamp(1.15rem, 2vw, 1.5rem)/1.3 var(--wb-display); overflow-wrap: anywhere; }
.reading-list-body h2 a { color: var(--wb-text); }
.reading-list-body h2 a:hover { color: var(--wb-accent); }
.reading-list-body p { margin: 0; color: var(--wb-muted); font-size: 0.9rem; line-height: 1.6; overflow-wrap: anywhere; }
.reading-list-actions { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 4px; }
.reading-list-actions .wb-action svg { width: 16px; height: 16px; }
@media (max-width: 620px) {
    .reading-list-item { grid-template-columns: minmax(0, 1fr); }
    .reading-list-cover { max-height: 180px; }
}
</style>
