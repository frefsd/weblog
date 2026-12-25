<script setup>
import { BookmarkIcon, BookmarkSlashIcon } from '@heroicons/vue/24/outline'
import { useReadingList } from '@/composables/reading-list'

const props = defineProps({
    article: { type: Object, required: true },
    compact: { type: Boolean, default: false },
})
const { has, toggle } = useReadingList()
</script>

<template>
    <button
        type="button"
        class="reading-list-button"
        :class="{ 'is-saved': has(props.article.id), 'is-compact': compact }"
        :aria-pressed="has(props.article.id) ? 'true' : 'false'"
        :aria-label="has(props.article.id) ? `从稍后读移除：${props.article.title || ''}` : `加入稍后读：${props.article.title || ''}`"
        :title="has(props.article.id) ? '从稍后读移除' : '加入稍后读'"
        @click="toggle(props.article)"
    >
        <BookmarkSlashIcon v-if="has(props.article.id)" aria-hidden="true" />
        <BookmarkIcon v-else aria-hidden="true" />
        <span v-if="!compact">{{ has(props.article.id) ? '已加入稍后读' : '加入稍后读' }}</span>
    </button>
</template>

<style scoped>
.reading-list-button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 44px;
    min-width: 44px;
    padding: 0 12px;
    border: 1px solid var(--wb-line);
    border-radius: 10px;
    background: var(--wb-panel);
    color: var(--wb-muted);
    font-size: 0.84rem;
    font-weight: 650;
    cursor: pointer;
    transition: color 160ms ease, border-color 160ms ease, background-color 160ms ease;
}
.reading-list-button.is-compact { padding: 0; width: 44px; }
.reading-list-button svg { width: 17px; height: 17px; flex: none; }
.reading-list-button:hover,
.reading-list-button.is-saved {
    border-color: var(--wb-accent);
    background: var(--wb-accent-soft);
    color: var(--wb-accent);
}
</style>
