<template>
    <n-card :bordered="false" size="small">
        <n-form ref="formRef" class="settings-form" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="博客名称" path="blogName">
                <n-input v-model:value="form.blogName" clearable />
            </n-form-item>

            <n-form-item label="作者名" path="author">
                <n-input v-model:value="form.author" clearable />
            </n-form-item>

            <n-form-item label="作者头像" path="avatar">
                <label class="avatar-uploader-container">
                    <img v-if="form.avatar" :src="form.avatar" class="avatar-img" alt="作者头像" />
                    <span v-else class="avatar-uploader-icon">+</span>
                    <input type="file" accept="image/*" class="avatar-file-input" @change="handleTitleImageChange" />
                </label>
            </n-form-item>

            <n-form-item label="介绍语">
                <n-input v-model:value="form.introduction" type="textarea" :autosize="{ minRows: 3, maxRows: 6 }" />
            </n-form-item>

            <n-form-item label="开启 GitHub 访问">
                <n-switch v-model:value="isGithubCheck" @update:value="githubSwitchChange" />
            </n-form-item>
            <n-form-item v-if="isGithubCheck" label="GitHub 主页访问地址">
                <n-input v-model:value="form.githubHome" clearable placeholder="请输入 GitHub 主页访问的 URL" />
            </n-form-item>

            <n-form-item label="开启 Gitee 访问">
                <n-switch v-model:value="isGiteeCheck" @update:value="giteeSwitchChange" />
            </n-form-item>
            <n-form-item v-if="isGiteeCheck" label="Gitee 主页访问地址">
                <n-input v-model:value="form.giteeHome" clearable placeholder="请输入 Gitee 主页访问的 URL" />
            </n-form-item>

            <n-form-item>
                <n-button type="primary" @click="onSubmit">保存</n-button>
            </n-form-item>
        </n-form>
    </n-card>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { uploadFile } from '@/api/admin/file'
import { showMessage } from '@/composables/util'
import { getBlogSettingDetail, updateBlogSetting } from '@/api/admin/blogsetting'

const isGithubCheck = ref(false)
const isGiteeCheck = ref(false)
const formRef = ref(null)

const form = reactive({
    blogName: '',
    author: '',
    avatar: '',
    introduction: '',
    githubHome: '',
    giteeHome: '',
})

const rules = {
    blogName: [{ required: true, message: '请输入博客名称', trigger: 'blur' }],
    author: [{ required: true, message: '请输入作者名称', trigger: 'blur' }],
    avatar: [{ required: true, message: '请选择作者头像', trigger: 'change' }],
}

const githubSwitchChange = (value) => {
    if (!value) form.githubHome = ''
}
const giteeSwitchChange = (value) => {
    if (!value) form.giteeHome = ''
}

const handleTitleImageChange = (event) => {
    const file = event.target.files?.[0]
    if (!file) return
    const formData = new FormData()
    formData.append('file', file)
    uploadFile(formData).then((e) => {
        if (e.success == false) {
            showMessage(e.message || '上传失败', 'error')
            return
        }
        form.avatar = e.data.url
        showMessage('头像上传成功', 'success')
    }).catch(() => {
        showMessage('网络错误，上传失败', 'error')
    })
}

function initBlogSetting() {
    getBlogSettingDetail().then((e) => {
        if (e.success == true) {
            const data = e.data
            form.blogName = data.blogName
            form.author = data.author
            form.avatar = data.avatar
            form.introduction = data.introduction
            isGithubCheck.value = !!data.githubHome
            form.githubHome = data.githubHome || ''
            isGiteeCheck.value = !!data.giteeHome
            form.giteeHome = data.giteeHome || ''
        }
    })
}

initBlogSetting()

async function onSubmit() {
    const { errors } = await formRef.value.validate()
    if (errors) return
    const e = await updateBlogSetting(form)
    if (e.success == false) {
        showMessage(e.message || '更新失败', 'warning')
        return
    }
    showMessage('更新成功', 'success')
    initBlogSetting()
}
</script>

<style scoped>
.settings-form { max-width: 760px; }
.avatar-uploader-container {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 150px;
    height: 150px;
    border: 1px dashed var(--wb-line-strong);
    border-radius: 8px;
    cursor: pointer;
    overflow: hidden;
    background: var(--wb-raised);
    transition: border-color 200ms ease;
}
.avatar-uploader-container:hover { border-color: var(--wb-accent); }
.avatar-file-input { display: none; }
.avatar-img { width: 100%; height: 100%; object-fit: cover; display: block; }
.avatar-uploader-icon { font-size: 36px; color: var(--wb-dim); }
</style>
