<template>
    <n-drawer v-model:show="showDrawer" :width="drawerSize" :mask-closable="false" :default-height="drawerSize">
        <n-drawer-content :title="title" closable>
            <div class="formDrawer">
                <div class="body"><slot></slot></div>
                <div class="footer">
                    <n-space justify="end">
                        <n-button type="primary" :loading="loading" @click="submit">{{ confirmText }}</n-button>
                        <n-button @click="close">取消</n-button>
                    </n-space>
                </div>
            </div>
        </n-drawer-content>
    </n-drawer>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useMediaQuery } from '@vueuse/core'

const showDrawer = ref(false)

const props = defineProps({
    title: String,
    size: { type: String, default: '45%' },
    destoryOnClose: { type: Boolean, default: false },
    confirmText: { type: String, default: '提交' },
})

const isNarrow = useMediaQuery('(max-width: 680px)')
const drawerSize = computed(() => isNarrow.value ? '100%' : props.size)
const loading = ref(false)
const showLoading = () => loading.value = true
const hideLoading = () => loading.value = false

const emit = defineEmits(['submit'])
const submit = () => emit('submit')
const open = () => showDrawer.value = true
const close = () => showDrawer.value = false

defineExpose({ open, close, showLoading, hideLoading })
</script>

<style>
.formDrawer { width: 100%; height: 100%; display: flex; flex-direction: column; }
.formDrawer .body { flex: 1; overflow-y: auto; }
.formDrawer .footer { margin-top: 12px; }
</style>
