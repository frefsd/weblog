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
        primaryColor: isDark.value ? '#38e1ff' : '#0e7fa8',
        primaryColorHover: isDark.value ? '#6aeaff' : '#1296bf',
        primaryColorPressed: isDark.value ? '#18b9d6' : '#0a668a',
        primaryColorSuppl: isDark.value ? '#38e1ff' : '#0e7fa8',
        infoColor: '#4f7cff',
        successColor: isDark.value ? '#5ff2c8' : '#18a058',
        warningColor: isDark.value ? '#f0c674' : '#d78b16',
        errorColor: isDark.value ? '#f2849e' : '#d03050',
        borderRadius: '10px',
        borderRadiusSmall: '6px',
    },
    Button: { heightMedium: '40px', heightLarge: '44px' },
    Input: { heightMedium: '40px', heightLarge: '44px' },
    Select: { heightMedium: '40px', heightLarge: '44px' },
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
                    <div class="cosmic-backdrop" aria-hidden="true"></div>
                    <router-view v-slot="{ Component, route }">
                        <Transition name="view-fade" mode="out-in">
                            <div
                                v-if="Component"
                                :key="route.matched[0]?.path === '/admin' ? '/admin' : route.fullPath"
                                class="app-view"
                            >
                                <component :is="Component" />
                            </div>
                        </Transition>
                    </router-view>
                </n-notification-provider>
            </n-dialog-provider>
        </n-message-provider>
    </n-config-provider>
</template>
