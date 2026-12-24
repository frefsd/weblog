<script setup>
import { computed, onMounted } from 'vue'
import {
    NConfigProvider, NMessageProvider, NDialogProvider, NNotificationProvider,
    darkTheme, zhCN, dateZhCN,
    useMessage, useDialog, useNotification,
} from 'naive-ui'
import { useTheme } from '@/composables/theme'
import { registerNaiveApi } from '@/composables/naiveBridge'

const { isDark } = useTheme()

const themeOverrides = computed(() => ({
    common: {
        fontFamily: 'Aptos, "Inter", system-ui, "PingFang SC", "Microsoft YaHei", sans-serif',
        fontFamilyMono: '"Cascadia Mono", "SFMono-Regular", Consolas, monospace',
        primaryColor: '#18a058',
        primaryColorHover: '#36ad6a',
        primaryColorPressed: '#0c7a43',
        primaryColorSuppl: '#36ad6a',
        infoColor: '#2080f0',
        successColor: '#18a058',
        warningColor: '#f0a020',
        errorColor: '#d03050',
        borderRadius: '6px',
        borderRadiusSmall: '4px',
    },
    Button: { heightMedium: '38px', heightLarge: '44px' },
    Input: { heightMedium: '38px', heightLarge: '44px' },
    Select: { heightMedium: '38px', heightLarge: '44px' },
    Pagination: { itemSizeMedium: '44px' },
}))

function NaiveApiBridge() {
    registerNaiveApi({
        message: useMessage(),
        dialog: useDialog(),
        notification: useNotification(),
    })
    return null
}
</script>

<template>
    <n-config-provider
        :theme="isDark ? darkTheme : null"
        :theme-overrides="themeOverrides"
        :locale="zhCN"
        :date-locale="dateZhCN"
    >
        <n-message-provider>
            <n-dialog-provider>
                <n-notification-provider>
                    <NaiveApiBridge />
                    <router-view v-slot="{ Component, route }">
                        <div v-if="Component" :key="route.matched[0]?.path === '/admin' ? '/admin' : route.fullPath" class="app-view">
                            <component :is="Component" />
                        </div>
                    </router-view>
                </n-notification-provider>
            </n-dialog-provider>
        </n-message-provider>
    </n-config-provider>
</template>
