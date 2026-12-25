<script setup>
import { h, reactive, ref } from 'vue'
import { NButton, NSpace, NTag } from 'naive-ui'
import { getProjectPageList, saveProject, deleteProject } from '@/api/admin/project'
import { getSeriesList } from '@/api/frontend/series'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'
import { PROJECT_STATUS } from '@/composables/p0Data'

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const searchName = ref('')
const searchStatus = ref(null)

const dialogOpen = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({
    id: null, name: '', description: '', techStackText: '',
    status: 'developing', githubUrl: '', cover: '', sort: 0,
})
const rules = {
    name: { required: true, message: '请输入项目名称', trigger: 'blur' },
}
const statusOptions = Object.entries(PROJECT_STATUS).map(([value, label]) => ({ label, value }))

async function getTableData() {
    tableLoading.value = true
    try {
        const res = await getProjectPageList({
            current: current.value, size: size.value,
            name: searchName.value || undefined, status: searchStatus.value || undefined,
        })
        if (res?.success) {
            tableData.value = res.data.records ?? []
            current.value = res.data.current ?? current.value
            size.value = res.data.size ?? size.value
            total.value = res.data.total ?? 0
        }
    } finally {
        tableLoading.value = false
    }
}

function reset() {
    searchName.value = ''
    searchStatus.value = null
    current.value = 1
    getTableData()
}

function openCreate() {
    Object.assign(form, {
        id: null, name: '', description: '', techStackText: '',
        status: 'developing', githubUrl: '', cover: '', sort: 0,
    })
    dialogOpen.value = true
}

function openEdit(row) {
    Object.assign(form, {
        id: row.id,
        name: row.name ?? '',
        description: row.description ?? '',
        techStackText: Array.isArray(row.techStack) ? row.techStack.join(', ') : '',
        status: row.status || 'developing',
        githubUrl: row.githubUrl ?? '',
        cover: row.cover ?? '',
        sort: row.sort ?? 0,
    })
    dialogOpen.value = true
}

async function submitForm() {
    const { errors } = await formRef.value.validate()
    if (errors) return
    saving.value = true
    try {
        const techStack = form.techStackText.split(/[,，]/).map(s => s.trim()).filter(Boolean)
        const res = await saveProject({
            id: form.id,
            name: form.name.trim(),
            description: form.description.trim(),
            techStack,
            status: form.status,
            githubUrl: form.githubUrl.trim(),
            cover: form.cover.trim(),
            sort: Number(form.sort) || 0,
        })
        if (!res?.success) { showMessage(res?.message || '保存失败', 'warning'); return }
        showMessage('保存成功', 'success')
        dialogOpen.value = false
        getTableData()
    } finally {
        saving.value = false
    }
}

async function removeRow(row) {
    try {
        await showModel(`是否确认删除项目「${row.name}」？`, 'warning', '提示')
        const res = await deleteProject(row.id)
        if (res?.success) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(res?.message || '删除失败', 'warning')
        }
    } catch { /* 用户取消 */ }
}

const columns = [
    { title: 'ID', key: 'id', width: 78 },
    { title: '项目名称', key: 'name', width: 180 },
    { title: '状态', key: 'status', width: 120, render: row => h(NTag, { size: 'small', type: row.status === 'archived' ? 'default' : 'info' }, { default: () => PROJECT_STATUS[row.status] || row.status || '-' }) },
    { title: '技术栈', key: 'techStack', render: row => Array.isArray(row.techStack) ? row.techStack.join(' / ') : '-' },
    { title: '排序', key: 'sort', width: 80 },
    { title: '创建时间', key: 'createTime', width: 170, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm') : '-' },
    {
        title: '操作', key: 'actions', width: 150,
        render: row => h(NSpace, null, {
            default: () => [
                h(NButton, { size: 'small', type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
                h(NButton, { size: 'small', type: 'error', onClick: () => removeRow(row) }, { default: () => '删除' }),
            ],
        }),
    },
]

getTableData()
</script>

<template>
    <n-card :bordered="false" size="small" class="admin-filter-card">
        <n-form inline label-placement="top" @submit.prevent="getTableData">
            <n-form-item label="项目名称">
                <n-input v-model:value="searchName" placeholder="输入关键词" class="filter-input" clearable />
            </n-form-item>
            <n-form-item label="状态">
                <n-select v-model:value="searchStatus" :options="statusOptions" placeholder="全部状态" class="filter-select" clearable />
            </n-form-item>
            <n-form-item class="filter-actions">
                <n-space>
                    <n-button type="primary" attr-type="submit">查询</n-button>
                    <n-button @click="reset">重置</n-button>
                </n-space>
            </n-form-item>
        </n-form>
    </n-card>

    <n-card :bordered="false" size="small">
        <n-button type="primary" @click="openCreate">新增项目</n-button>
        <n-data-table :columns="columns" :data="tableData" :loading="tableLoading" :bordered="false" :single-line="false" striped class="mt-4" :row-key="row => row.id" />
        <div class="mt-5 flex justify-center">
            <n-pagination
                :page="current" :page-size="size" :page-count="Math.ceil(total / size)"
                :page-sizes="[10, 20, 50]" show-size-picker
                @update:page="getTableData" @update:page-size="s => { size = s; getTableData() }"
            />
        </div>
    </n-card>

    <n-modal v-model:show="dialogOpen" preset="card" :title="form.id ? '编辑项目' : '新增项目'" style="width: min(560px, calc(100vw - 32px))">
        <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="项目名称" path="name">
                <n-input v-model:value="form.name" maxlength="120" show-count clearable />
            </n-form-item>
            <n-form-item label="项目简介">
                <n-input v-model:value="form.description" type="textarea" maxlength="500" show-count />
            </n-form-item>
            <n-form-item label="技术栈（逗号分隔）">
                <n-input v-model:value="form.techStackText" placeholder="Spring Boot, Vue 3" />
            </n-form-item>
            <div class="grid grid-cols-2 gap-3">
                <n-form-item label="状态">
                    <n-select v-model:value="form.status" :options="statusOptions" />
                </n-form-item>
                <n-form-item label="排序值">
                    <n-input-number v-model:value="form.sort" :min="0" class="w-full" />
                </n-form-item>
            </div>
            <n-form-item label="GitHub 链接">
                <n-input v-model:value="form.githubUrl" maxlength="300" clearable />
            </n-form-item>
            <n-form-item label="封面地址">
                <n-input v-model:value="form.cover" maxlength="300" clearable />
            </n-form-item>
        </n-form>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="dialogOpen = false">取消</n-button>
                <n-button type="primary" :loading="saving" @click="submitForm">提交</n-button>
            </div>
        </template>
    </n-modal>
</template>
