<script setup>
import { h, reactive, ref } from 'vue'
import { NButton, NSpace } from 'naive-ui'
import { getSeriesPageList, saveSeries, deleteSeries, setArticleSeries } from '@/api/admin/series'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const searchName = ref('')

const dialogOpen = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', description: '', cover: '' })
const rules = {
    name: { required: true, message: '请输入系列名称', trigger: 'blur' },
}

const articleDialogOpen = ref(false)
const articleSaving = ref(false)
const articleFormRef = ref(null)
const articleForm = reactive({ articleId: null, seriesId: null, seriesOrder: null })
const articleRules = {
    articleId: { required: true, message: '请输入文章 ID', trigger: 'blur' },
}

async function getTableData() {
    tableLoading.value = true
    try {
        const res = await getSeriesPageList({ current: current.value, size: size.value, name: searchName.value || undefined })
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
    current.value = 1
    getTableData()
}

function openCreate() {
    Object.assign(form, { id: null, name: '', description: '', cover: '' })
    dialogOpen.value = true
}

function openEdit(row) {
    Object.assign(form, { id: row.id, name: row.name ?? '', description: row.description ?? '', cover: row.cover ?? '' })
    dialogOpen.value = true
}

async function submitForm() {
    const { errors } = await formRef.value.validate()
    if (errors) return
    saving.value = true
    try {
        const res = await saveSeries({
            id: form.id,
            name: form.name.trim(),
            description: form.description.trim(),
            cover: form.cover.trim(),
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
        await showModel(`是否确认删除系列「${row.name}」？删除后不会删除文章，仅解除归属。`, 'warning', '提示')
        const res = await deleteSeries(row.id)
        if (res?.success) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(res?.message || '删除失败', 'warning')
        }
    } catch { /* 用户取消 */ }
}

function openArticleSeries() {
    Object.assign(articleForm, { articleId: null, seriesId: null, seriesOrder: null })
    articleDialogOpen.value = true
}

async function submitArticleSeries() {
    const { errors } = await articleFormRef.value.validate()
    if (errors) return
    articleSaving.value = true
    try {
        const res = await setArticleSeries({
            articleId: Number(articleForm.articleId),
            seriesId: articleForm.seriesId == null ? null : Number(articleForm.seriesId),
            seriesOrder: articleForm.seriesOrder == null ? null : Number(articleForm.seriesOrder),
        })
        if (!res?.success) { showMessage(res?.message || '设置失败', 'warning'); return }
        showMessage(articleForm.seriesId == null ? '已取消文章系列归属' : '文章系列设置成功', 'success')
        articleDialogOpen.value = false
        getTableData()
    } finally {
        articleSaving.value = false
    }
}

const columns = [
    { title: 'ID', key: 'id', width: 78 },
    { title: '系列名称', key: 'name', width: 180 },
    { title: '简介', key: 'description' },
    { title: '文章数', key: 'articleCount', width: 90 },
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
            <n-form-item label="系列名称">
                <n-input v-model:value="searchName" placeholder="输入关键词" class="filter-input" clearable />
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
        <n-space>
            <n-button type="primary" @click="openCreate">新增系列</n-button>
            <n-button @click="openArticleSeries">设置文章系列</n-button>
        </n-space>
        <n-data-table :columns="columns" :data="tableData" :loading="tableLoading" :bordered="false" :single-line="false" striped class="mt-4" :row-key="row => row.id" />
        <div class="mt-5 flex justify-center">
            <n-pagination
                :page="current" :page-size="size" :page-count="Math.ceil(total / size)"
                :page-sizes="[10, 20, 50]" show-size-picker
                @update:page="getTableData" @update:page-size="s => { size = s; getTableData() }"
            />
        </div>
    </n-card>

    <n-modal v-model:show="dialogOpen" preset="card" :title="form.id ? '编辑系列' : '新增系列'" style="width: min(520px, calc(100vw - 32px))">
        <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="系列名称" path="name">
                <n-input v-model:value="form.name" maxlength="120" show-count clearable />
            </n-form-item>
            <n-form-item label="系列简介">
                <n-input v-model:value="form.description" type="textarea" maxlength="500" show-count />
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

    <n-modal v-model:show="articleDialogOpen" preset="card" title="设置文章所属系列与顺序" style="width: min(480px, calc(100vw - 32px))">
        <n-form ref="articleFormRef" :model="articleForm" :rules="articleRules" label-placement="top">
            <n-form-item label="文章 ID" path="articleId">
                <n-input-number v-model:value="articleForm.articleId" :min="1" class="w-full" />
            </n-form-item>
            <n-form-item label="所属系列（留空则取消归属）">
                <n-select v-model:value="articleForm.seriesId" :options="tableData.map(s => ({ label: s.name, value: s.id }))" clearable placeholder="不归属系列" />
            </n-form-item>
            <n-form-item label="系列内顺序">
                <n-input-number v-model:value="articleForm.seriesOrder" :min="0" class="w-full" placeholder="升序排列" />
            </n-form-item>
        </n-form>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="articleDialogOpen = false">取消</n-button>
                <n-button type="primary" :loading="articleSaving" @click="submitArticleSeries">提交</n-button>
            </div>
        </template>
    </n-modal>
</template>
