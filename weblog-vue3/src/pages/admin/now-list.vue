<script setup>
import { h, reactive, ref } from 'vue'
import { NButton, NSpace, NTag } from 'naive-ui'
import { getNowPageList, saveNowEntry, deleteNowEntry } from '@/api/admin/now'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const searchCategory = ref('')

const dialogOpen = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, category: '随笔', content: '' })
const rules = {
    content: { required: true, message: '请输入日志内容', trigger: 'blur' },
}

async function getTableData() {
    tableLoading.value = true
    try {
        const res = await getNowPageList({
            current: current.value, size: size.value,
            category: searchCategory.value || undefined,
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
    searchCategory.value = ''
    current.value = 1
    getTableData()
}

function openCreate() {
    Object.assign(form, { id: null, category: '随笔', content: '' })
    dialogOpen.value = true
}

function openEdit(row) {
    Object.assign(form, { id: row.id, category: row.category || '随笔', content: row.content || '' })
    dialogOpen.value = true
}

async function submitForm() {
    const { errors } = await formRef.value.validate()
    if (errors) return
    saving.value = true
    try {
        const res = await saveNowEntry({
            id: form.id,
            category: form.category.trim(),
            content: form.content.trim(),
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
        await showModel('是否确认删除该条观测日志？', 'warning', '提示')
        const res = await deleteNowEntry(row.id)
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
    { title: '类别', key: 'category', width: 110, render: row => h(NTag, { size: 'small' }, { default: () => row.category || '随笔' }) },
    { title: '内容', key: 'content', render: row => row.content },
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
            <n-form-item label="类别">
                <n-input v-model:value="searchCategory" placeholder="输入类别关键词" class="filter-input" clearable />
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
        <n-button type="primary" @click="openCreate">新增日志</n-button>
        <n-data-table :columns="columns" :data="tableData" :loading="tableLoading" :bordered="false" :single-line="false" striped class="mt-4" :row-key="row => row.id" />
        <div class="mt-5 flex justify-center">
            <n-pagination
                :page="current" :page-size="size" :page-count="Math.ceil(total / size)"
                :page-sizes="[10, 20, 50]" show-size-picker
                @update:page="getTableData" @update:page-size="s => { size = s; getTableData() }"
            />
        </div>
    </n-card>

    <n-modal v-model:show="dialogOpen" preset="card" :title="form.id ? '编辑观测日志' : '新增观测日志'" style="width: min(520px, calc(100vw - 32px))">
        <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="类别">
                <n-input v-model:value="form.category" maxlength="30" placeholder="阅读 / 折腾 / 踩坑 / 随笔" clearable />
            </n-form-item>
            <n-form-item label="日志内容" path="content">
                <n-input v-model:value="form.content" type="textarea" :autosize="{ minRows: 4, maxRows: 10 }" placeholder="记录最近的动态…" />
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
