<script setup>
import { reactive, ref, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeftIcon, ArrowRightIcon, CommandLineIcon } from '@heroicons/vue/24/outline'
import { login } from '@/api/admin/user'
import { showMessage } from '@/composables/util'
import { setToken } from '@/composables/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref(null)
const loading = shallowRef(false)
const form = reactive({ username: '', password: '' })
const rules = {
    username: [{ required: true, message: '用户名不能为空', trigger: 'blur' }],
    password: [{ required: true, message: '密码不能为空', trigger: 'blur' }],
}

async function onSubmit() {
    if (loading.value) return
    const { errors } = await formRef.value.validate()
    if (errors) return

    loading.value = true
    try {
        const result = await login(form.username, form.password)
        if (!result.success) {
            showMessage(result.message, 'error')
            return
        }
        setToken(result.data.token)
        showMessage('登录成功', 'success')
        const redirect = typeof route.query.redirect === 'string' ? router.resolve(route.query.redirect) : null
        const target = redirect?.matched[0]?.path === '/admin' ? redirect.fullPath : '/admin'
        await router.replace(target)
    } catch {
        // The request interceptor provides the error message.
    } finally {
        loading.value = false
    }
}
</script>

<template>
    <main class="login-page">
        <div class="login-scenery">
            <RouterLink to="/" class="login-brand">
                <span><CommandLineIcon aria-hidden="true" /></span> WeBlog
            </RouterLink>
            <div class="login-caption">记录技术 · 分享成长</div>
        </div>

        <section class="login-content" aria-labelledby="login-title">
            <div class="login-form-wrap">
                <RouterLink to="/" class="login-back"><ArrowLeftIcon aria-hidden="true" /> 返回博客</RouterLink>
                <h1 id="login-title">登录后台</h1>
                <p class="login-subtitle">欢迎回来，请输入管理员账号继续</p>
                <n-form ref="formRef" class="login-form" :rules="rules" :model="form" label-placement="top" @submit.prevent="onSubmit">
                    <n-form-item label="用户名" path="username">
                        <n-input v-model:value="form.username" name="username" autocomplete="username" placeholder="请输入用户名" size="large" clearable />
                    </n-form-item>
                    <n-form-item label="密码" path="password">
                        <n-input v-model:value="form.password" name="password" type="password" autocomplete="current-password" placeholder="请输入密码" show-password-on="click" size="large" />
                    </n-form-item>
                    <n-button type="primary" attr-type="submit" :loading="loading" class="login-submit" size="large">
                        {{ loading ? '正在登录…' : '登录' }}
                        <ArrowRightIcon v-if="!loading" aria-hidden="true" />
                    </n-button>
                </n-form>
            </div>
        </section>
    </main>
</template>

<style scoped>
.login-page {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
    min-height: 100vh;
    min-height: 100dvh;
}

.login-scenery {
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    padding: clamp(24px, 4vw, 56px);
    background:
        radial-gradient(ellipse 60% 55% at 70% 35%, rgba(24, 160, 88, 0.14), transparent 70%),
        linear-gradient(145deg, var(--wb-accent-soft), var(--wb-panel));
    border-right: 1px solid var(--wb-line);
}

.login-brand {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    color: var(--wb-text);
    font: 750 1.6rem/1.2 var(--wb-display);
}
.login-brand span {
    display: grid;
    width: 42px;
    height: 42px;
    place-items: center;
    border-radius: 10px;
    background: var(--wb-accent);
    color: var(--wb-accent-ink);
}
.login-brand svg { width: 23px; height: 23px; }

.login-caption {
    color: var(--wb-muted);
    font-size: 1.5rem;
    font-weight: 700;
    letter-spacing: 0.02em;
}

.login-content { display: grid; align-items: center; justify-items: center; padding: clamp(24px, 6vw, 76px); }
.login-form-wrap { width: min(100%, 400px); }
.login-back { display: inline-flex; min-height: 44px; align-items: center; gap: 6px; color: var(--wb-dim); font-size: 0.85rem; }
.login-back:hover { color: var(--wb-accent); }
.login-back svg { width: 16px; height: 16px; }
.login-form-wrap h1 { font: 750 clamp(2rem, 4vw, 2.8rem)/1.28 var(--wb-display); margin: 12px 0 6px; }
.login-subtitle { margin: 0 0 26px; color: var(--wb-muted); font-size: 0.92rem; }
.login-submit { width: 100%; min-height: 44px; margin-top: 8px; }
.login-submit svg { width: 17px; height: 17px; margin-left: 9px; }

@media (max-width: 740px) {
    .login-page { grid-template-columns: minmax(0, 1fr); grid-template-rows: 150px 1fr; }
    .login-scenery { border-right: 0; border-bottom: 1px solid var(--wb-line); }
    .login-caption { font-size: 1.1rem; }
    .login-content { align-items: start; padding-top: 23px; }
}
</style>
