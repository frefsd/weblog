<template>
    <n-card :bordered="false" size="small" class="admin-filter-card">
        <n-form inline label-placement="top" @submit.prevent="getTableData">
            <n-form-item label="分类名称">
                <n-input v-model:value="searchCategoryName" placeholder="输入关键词" class="filter-input" clearable />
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
        <n-button type="primary" @click="isAddCatagoryDialogShow = true">新增</n-button>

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

    <n-modal v-model:show="isAddCatagoryDialogShow" preset="card" title="新增分类" style="width: min(480px, calc(100vw - 32px))">
        <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="分类名称" path="name">
                <n-input v-model:value="form.name" autocomplete="off" maxlength="10" show-count clearable />
            </n-form-item>
        </n-form>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="isAddCatagoryDialogShow = false">取消</n-button>
                <n-button type="primary" @click="addCategorySubmit">提交</n-button>
            </div>
        </template>
    </n-modal>
</template>

<script setup>
import { ref, reactive, h } from 'vue'
import { NButton, NSpace } from 'naive-ui'
import { addCategory, getCategoryPageList, deleteCategory } from '@/api/admin/category'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const isAddCatagoryDialogShow = ref(false)
const searchCategoryName = ref('')
const pickDate = ref(null)
const startDate = ref(null)
const endDate = ref(null)

const reset = () => {
    pickDate.value = null
    startDate.value = null
    endDate.value = null
    searchCategoryName.value = ''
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

const form = reactive({ name: '' })
const formRef = ref(null)
const rules = {
    name: [
        { required: true, message: '请输入分类名称', trigger: 'blur' },
        { min: 1, max: 10, message: '分类名称字数要求大于1个字符，小于10个字符', trigger: 'blur' },
    ],
}

async function addCategorySubmit() {
    const { errors } = await formRef.value.validate()
    if (errors) return
    const e = await addCategory(form)
    if (e.success == false) {
        showMessage(e.message, 'warning')
        return
    }
    showMessage('添加成功', 'success')
    isAddCatagoryDialogShow.value = false
    form.name = ''
    getTableData()
}

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const total = ref(0)
const size = ref(10)

const columns = [
    { title: '分类名称', key: 'name', width: 180 },
    { title: '创建时间', key: 'createTime', width: 180, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
    {
        title: '操作', key: 'actions',
        render: row => h(NButton, { size: 'small', type: 'error', onClick: () => deleteCategorySubmit(row) }, { default: () => '删除' }),
    },
]

function getTableData() {
    tableLoading.value = true
    getCategoryPageList({
        current: current.value,
        size: size.value,
        startDate: startDate.value,
        endDate: endDate.value,
        categoryName: searchCategoryName.value,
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

async function deleteCategorySubmit(row) {
    try {
        await showModel('是否确认要删除该分类?', 'warning', '提示')
        const e = await deleteCategory(row.id)
        if (e.success == true) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(e.message, 'warning')
        }
    } catch { /* 用户取消 */ }
}
</script>
