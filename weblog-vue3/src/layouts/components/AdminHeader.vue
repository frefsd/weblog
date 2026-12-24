<script setup>
import { computed, reactive, ref, shallowRef } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { useFullscreen } from '@vueuse/core'
import {
    ArrowPathIcon, ArrowsPointingInIcon, ArrowsPointingOutIcon, Bars3Icon, ChevronDownIcon,
    ChevronDoubleLeftIcon, ChevronDoubleRightIcon, HomeIcon, MoonIcon, SunIcon, UserCircleIcon, XMarkIcon,
} from '@heroicons/vue/24/outline'
import { showModel, showMessage } from '@/composables/util'
import { useTheme } from '@/composables/theme'
import { updateAdminPassword } from '@/api/admin/user'

defineProps({
    compact: { type: Boolean, default: false },
    navigationOpen: { type: Boolean, default: false },
})
const emit = defineEmits(['toggle-compact', 'toggle-navigation'])
const store = useStore()
const router = useRouter()
const { isFullscreen, isSupported: fullscreenSupported, toggle: toggleFullscreen } = useFullscreen()
const { isDark, toggleTheme } = useTheme()
const themeLabel = computed(() => isDark.value ? '切换到浅色模式' : '切换到深色模式')
const fullscreenLabel = computed(() => isFullscreen.value ? '退出全屏' : '全屏')
const username = computed(() => store.state.user?.username || '')
const accountOptions = [
    { label: '修改密码', key: 'updatePassword' },
    { label: '退出登录', key: 'logout' },
]
const dialogOpen = shallowRef(false)
const saving = shallowRef(false)
const formRef = ref(null)
const form = reactive({ oldPassword: '', newPassword: '', rePassword: '' })
const rules = {
    oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
    newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }],
    rePassword: [{ required: true, message: '请再次输入新密码', trigger: 'blur' }],
}

function refresh() {
    window.location.reload()
}

async function savePassword() {
    if (saving.value) return
    const { errors } = await formRef.value.validate()
    if (errors || saving.value) return
    if (form.newPassword !== form.rePassword) {
        showMessage('两次输入的密码不一致', 'warning')
        return
    }

    saving.value = true
    try {
        const response = await updateAdminPassword({ username: username.value, ...form })
        if (!response.success) {
            showMessage(response.message, 'warning')
            return
        }
        dialogOpen.value = false
        await store.dispatch('logout')
        await router.push('/login')
        showMessage('密码已更新，请重新登录', 'success')
    } catch {
        // The request interceptor provides the error message.
    } finally {
        saving.value = false
    }
}

function resetPasswordForm() {
    Object.assign(form, { oldPassword: '', newPassword: '', rePassword: '' })
    formRef.value?.clearValidate()
}

async function handleCommand(command) {
    if (command === 'updatePassword') {
        resetPasswordForm()
        dialogOpen.value = true
    } else if (command === 'logout') {
        try {
            await showModel('是否确定要退出登录？')
            await store.dispatch('logout')
            await router.push('/login')
            showMessage('退出登录成功', 'success')
        } catch {
            // The user cancelled the confirmation dialog.
        }
    }
}
</script>

<template>
    <header class="admin-header">
        <button
            type="button"
            class="wb-icon-button desktop-toggle"
            :aria-label="compact ? '展开侧栏' : '收起侧栏'"
            :title="compact ? '展开侧栏' : '收起侧栏'"
            @click="emit('toggle-compact')"
        >
            <ChevronDoubleRightIcon v-if="compact" aria-hidden="true" />
            <ChevronDoubleLeftIcon v-else aria-hidden="true" />
        </button>
        <button
            type="button"
            class="wb-icon-button mobile-toggle"
            aria-controls="admin-navigation"
            :aria-expanded="navigationOpen"
            :aria-label="navigationOpen ? '关闭后台导航' : '打开后台导航'"
            @click="emit('toggle-navigation')"
        >
            <XMarkIcon v-if="navigationOpen" aria-hidden="true" />
            <Bars3Icon v-else aria-hidden="true" />
        </button>

        <RouterLink to="/admin" class="workspace-label">工作台</RouterLink>

        <div class="admin-actions">
            <RouterLink to="/" class="wb-action visit-link" aria-label="查看博客" title="查看博客">
                <HomeIcon aria-hidden="true" /> <span>查看博客</span>
            </RouterLink>
            <button type="button" class="wb-icon-button refresh" aria-label="刷新页面" title="刷新页面" @click="refresh">
                <ArrowPathIcon aria-hidden="true" />
            </button>
            <button v-if="fullscreenSupported" type="button" class="wb-icon-button fullscreen" :aria-label="fullscreenLabel" :title="fullscreenLabel" @click="toggleFullscreen">
                <ArrowsPointingInIcon v-if="isFullscreen" aria-hidden="true" />
                <ArrowsPointingOutIcon v-else aria-hidden="true" />
            </button>
            <button type="button" class="wb-icon-button" :aria-label="themeLabel" :title="themeLabel" @click="toggleTheme">
                <SunIcon v-if="isDark" aria-hidden="true" />
                <MoonIcon v-else aria-hidden="true" />
            </button>
            <n-dropdown trigger="click" :options="accountOptions" @select="handleCommand">
                <button type="button" class="wb-action admin-account" aria-label="账号设置" title="账号设置">
                    <UserCircleIcon aria-hidden="true" />
                    <span>{{ username || '账号' }}</span>
                    <ChevronDownIcon class="chevron" aria-hidden="true" />
                </button>
            </n-dropdown>
        </div>
    </header>

    <n-modal v-model:show="dialogOpen" preset="card" title="修改密码" style="width: min(480px, calc(100vw - 32px))" @after-leave="resetPasswordForm">
        <n-form ref="formRef" :rules="rules" :model="form" label-placement="top" @submit.prevent="savePassword">
            <n-form-item label="用户名">
                <n-input :value="username" disabled autocomplete="username" />
            </n-form-item>
            <n-form-item label="当前密码" path="oldPassword">
                <n-input v-model:value="form.oldPassword" type="password" autocomplete="current-password" show-password-on="click" />
            </n-form-item>
            <n-form-item label="新密码" path="newPassword">
                <n-input v-model:value="form.newPassword" type="password" autocomplete="new-password" show-password-on="click" />
            </n-form-item>
            <n-form-item label="确认密码" path="rePassword">
                <n-input v-model:value="form.rePassword" type="password" autocomplete="new-password" show-password-on="click" />
            </n-form-item>
            <button type="submit" class="sr-only" tabindex="-1">保存密码</button>
        </n-form>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="dialogOpen = false">取消</n-button>
                <n-button type="primary" :loading="saving" @click="savePassword">保存密码</n-button>
            </div>
        </template>
    </n-modal>
</template>

<style scoped>
.admin-header {
    display: flex;
    min-height: 62px;
    align-items: center;
    gap: 11px;
    padding-inline: clamp(12px, 2.4vw, 28px);
}

.workspace-label { font: 700 1rem/1.1 var(--wb-display); white-space: nowrap; letter-spacing: 0.02em; }
.workspace-label::before {
    content: "";
    display: inline-block;
    width: 6px;
    height: 6px;
    margin-inline-end: 9px;
    border-radius: 50%;
    background: var(--wb-accent);
    box-shadow: 0 0 8px var(--wb-accent);
    vertical-align: 2px;
}
.workspace-label:hover { color: var(--wb-accent); }
.admin-actions { margin-left: auto; min-width: 0; display: flex; align-items: center; gap: 6px; }
.admin-header .wb-action { min-height: 44px; }
.admin-header .wb-icon-button { min-height: 44px; width: 44px; }
.admin-account span { max-width: 13ch; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.admin-account .chevron { width: 11px; }
.mobile-toggle { display: none; }

@media (max-width: 860px) {
    .desktop-toggle { display: none; }
    .mobile-toggle { display: inline-flex; }
}
@media (max-width: 535px) {
    .admin-header { gap: 7px; }
    .admin-actions { gap: 4px; }
    .admin-actions .fullscreen,
    .admin-actions .refresh { display: none; }
    .visit-link span,
    .admin-account span,
    .admin-account .chevron { display: none; }
    .admin-header .wb-action { width: 44px; padding: 0; }
}
@media (pointer: coarse) {
    .admin-header .wb-icon-button,
    .admin-header .wb-action { min-height: 44px; }
}
</style>
