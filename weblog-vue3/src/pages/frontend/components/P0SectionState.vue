<script setup>
defineProps({
    state: { type: String, required: true },
    emptyText: { type: String, default: '暂无内容' },
    failedText: { type: String, default: '内容加载失败，请稍后重试。' },
    rows: { type: Number, default: 2 },
    empty: { type: Boolean, default: false },
})
const emit = defineEmits(['retry'])
</script>

<template>
    <div v-if="state === 'loading'" class="p0-skeletons" aria-label="正在加载内容" aria-busy="true">
        <div v-for="index in rows" :key="index" class="wb-panel p0-skeleton-row">
            <span class="skeleton p0-skeleton-line p0-skeleton-line--title"></span>
            <span class="skeleton p0-skeleton-line"></span>
            <span class="skeleton p0-skeleton-line p0-skeleton-line--short"></span>
        </div>
    </div>
    <div v-else-if="state === 'failed'" class="wb-panel wb-state" role="status">
        <p>{{ failedText }}</p>
        <button type="button" class="wb-action" @click="emit('retry')">重新加载</button>
    </div>
    <p v-else-if="state === 'ready' && empty" class="wb-panel wb-state">{{ emptyText }}</p>
</template>

<style scoped>
.p0-skeletons {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr));
    gap: 14px;
}
.p0-skeleton-row {
    display: grid;
    align-content: start;
    gap: 10px;
    padding: 18px;
    min-height: 132px;
}
.p0-skeleton-line { display: block; height: 12px; border-radius: 6px; }
.p0-skeleton-line--title { width: 58%; height: 20px; }
.p0-skeleton-line--short { width: 36%; }
</style>
