<template>
    <n-card :bordered="false" size="small" class="admin-filter-card">
        <n-form inline label-placement="top" @submit.prevent="getTableData">
            <n-form-item label="标签名称">
                <n-input v-model:value="searchTagName" placeholder="输入关键词" class="filter-input" clearable />
            </n-form-item>
            <n-form-item label="创建日期">
                <n-date-picker
                    v-model:value="pickDate"
                    type="daterange"
                    :shortcuts="shortcuts"
                    class="filter-date"
                    clearable
                    @update:value="datepickerChange"
                />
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
        <n-button type="primary" @click="isTagPublishDialogShow = true">新增</n-button>

        <n-data-table
            :columns="columns"
            :data="tableData"
            :loading="tableLoading"
            :bordered="false"
            :single-line="false"
            striped
            class="mt-4"
            :row-key="row => row.id"
        />

        <div class="mt-5 flex justify-center">
            <n-pagination
                :page="current"
                :page-size="size"
                :page-count="Math.ceil(total / size)"
                :page-sizes="[10, 20, 50]"
                show-size-picker
                @update:page="getTableData"
                @update:page-size="handleSizeChange"
            />
        </div>
    </n-card>

    <n-modal v-model:show="isTagPublishDialogShow" preset="card" title="新增标签" style="width: min(480px, calc(100vw - 32px))">
        <div class="flex flex-wrap gap-2 mb-3">
            <n-tag v-for="tag in dynamicTags" :key="tag" closable type="info" round @close="handleClose(tag)">
                {{ tag }}
            </n-tag>
        </div>
        <n-space>
            <n-input v-if="inputVisible" v-model:value="inputValue" size="small" style="width: 120px"
                @keyup.enter="handleInputConfirm" @blur="handleInputConfirm" />
            <n-button v-else size="small" @click="inputVisible = true">+ 新增标签</n-button>
        </n-space>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="isTagPublishDialogShow = false">取消</n-button>
                <n-button type="primary" @click="addTagsSubmit">提交</n-button>
            </div>
        </template>
    </n-modal>
</template>

<script setup>
import { ref, h, nextTick } from 'vue'
import { NTag, NButton } from 'naive-ui'
import { addTags, getTagPageList, deleteTag } from '@/api/admin/tag'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const isTagPublishDialogShow = ref(false)
const searchTagName = ref('')
const pickDate = ref(null)
const startDate = ref(null)
const endDate = ref(null)

const reset = () => {
    pickDate.value = null
    startDate.value = null
    endDate.value = null
    searchTagName.value = ''
    getTableData()
}

const datepickerChange = (range) => {
    startDate.value = range?.[0] ? moment(range[0]).format('YYYY-MM-DD HH:mm:ss') : null
    endDate.value = range?.[1] ? moment(range[1]).format('YYYY-MM-DD HH:mm:ss') : null
}

const shortcuts = [
    { label: '最近一周', value: () => [Date.now() - 3600 * 1000 * 24 * 7, Date.now()] },
    { label: '最近一个月', value: () => [Date.now() - 3600 * 1000 * 24 * 30, Date.now()] },
    { label: '最近三个月', value: () => [Date.now() - 3600 * 1000 * 24 * 90, Date.now()] },
]

const inputValue = ref('')
const dynamicTags = ref([])
const inputVisible = ref(false)

const handleClose = (tag) => {
    dynamicTags.value.splice(dynamicTags.value.indexOf(tag), 1)
}
const showInput = () => {
    inputVisible.value = true
    nextTick(() => {})
}
const handleInputConfirm = () => {
    if (inputValue.value && !dynamicTags.value.includes(inputValue.value)) {
        dynamicTags.value.push(inputValue.value)
    }
    inputVisible.value = false
    inputValue.value = ''
}

async function addTagsSubmit() {
    if (!dynamicTags.value.length) {
        showMessage('请至少添加一个标签', 'warning')
        return
    }
    const e = await addTags({ tags: dynamicTags.value })
    if (e.success == false) {
        showMessage(e.message, 'warning')
        return
    }
    showMessage('添加成功', 'success')
    isTagPublishDialogShow.value = false
    dynamicTags.value = []
    getTableData()
}

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const total = ref(0)
const size = ref(10)

const columns = [
    { title: '名称', key: 'name', width: 180, render: row => h(NTag, { type: 'info' }, { default: () => row.name }) },
    { title: '创建时间', key: 'createTime', width: 180, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
    { title: '操作', key: 'actions', render: row => h(NButton, { size: 'small', type: 'error', onClick: () => deleteTagSubmit(row) }, { default: () => '删除' }) },
]

function getTableData() {
    tableLoading.value = true
    getTagPageList({
        current: current.value,
        size: size.value,
        startDate: startDate.value,
        endDate: endDate.value,
        tagName: searchTagName.value,
    }).then((res) => {
        if (res.success == true) {
            tableData.value = res.data.records
            current.value = res.data.current
            total.value = res.data.total
            size.value = res.data.size
        }
    }).finally(() => {
        tableLoading.value = false
    })
}
getTableData()

const handleSizeChange = (e) => {
    size.value = e
    getTableData()
}

async function deleteTagSubmit(row) {
    try {
        await showModel('是否确认要删除该标签?', 'warning', '提示')
        const e = await deleteTag(row.id)
        if (e.success == true) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(e.message, 'warning')
        }
    } catch { /* 用户取消 */ }
}
</script>
