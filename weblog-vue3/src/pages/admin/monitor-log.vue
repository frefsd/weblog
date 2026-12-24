<template>
    <n-card :bordered="false" size="small" class="admin-filter-card">
        <n-form inline label-placement="top" @submit.prevent="getTableData">
            <n-form-item label="日志级别">
                <n-select
                    v-model:value="searchLevel"
                    :options="levelOptions"
                    placeholder="全部级别"
                    clearable
                    class="filter-select"
                />
            </n-form-item>
            <n-form-item label="日志类型">
                <n-select
                    v-model:value="searchType"
                    :options="typeOptions"
                    placeholder="全部类型"
                    clearable
                    class="filter-select"
                />
            </n-form-item>
            <n-form-item class="filter-actions">
                <n-space>
                    <n-button type="primary" attr-type="submit">查询</n-button>
                    <n-button @click="reset">重置</n-button>
                    <n-button type="error" quaternary @click="clearLogs">清空</n-button>
                </n-space>
            </n-form-item>
        </n-form>
    </n-card>

    <n-card :bordered="false" size="small">
        <n-data-table
            :columns="columns"
            :data="tableData"
            :loading="tableLoading"
            :bordered="false"
            :single-line="false"
            striped
            :row-key="row => row.id"
            :render-expand="renderExpand"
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
</template>

<script setup>
import { ref, h } from 'vue'
import { NTag } from 'naive-ui'
import { getLogPageList, clearAllLogs } from '@/api/admin/monitor'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const searchLevel = ref(null)
const searchType = ref(null)
const levelOptions = [
    { label: 'ERROR', value: 'ERROR' },
    { label: 'WARN', value: 'WARN' },
    { label: 'INFO', value: 'INFO' },
]
const typeOptions = [
    { label: 'HTTP 请求', value: 'HTTP_REQUEST' },
    { label: '外部 API', value: 'EXTERNAL_API' },
    { label: '业务日志', value: 'BUSINESS' },
]
const levelType = (level) => level === 'ERROR' ? 'error' : level === 'WARN' ? 'warning' : 'default'
const typeLabel = (type) => type === 'HTTP_REQUEST' ? 'HTTP请求' : type === 'EXTERNAL_API' ? '外部API' : '业务日志'

const renderExpand = (row) => h('div', { class: 'p-4 text-sm' }, [
    h('div', { class: 'mb-2' }, [
        h('span', { class: 'monitor-field-label' }, '错误消息：'),
        h('span', { style: 'color: var(--wb-danger)' }, row.errorMessage || '-'),
    ]),
    h('div', { class: 'mb-2' }, [
        h('span', { class: 'monitor-field-label' }, '请求耗时：'),
        `${row.duration}ms`,
    ]),
    row.stackTrace ? h('div', null, [
        h('span', { class: 'monitor-field-label' }, '堆栈跟踪：'),
        h('pre', { class: 'mt-1 text-xs' }, row.stackTrace),
    ]) : null,
])

const columns = [
    { type: 'expand', renderExpand },
    { title: '级别', key: 'level', width: 90, render: row => h(NTag, { size: 'small', type: levelType(row.level) }, { default: () => row.level }) },
    { title: '类型', key: 'type', width: 110, render: row => h(NTag, { size: 'small' }, { default: () => typeLabel(row.type) }) },
    { title: '方法', key: 'method', minWidth: 220, ellipsis: { tooltip: true }, render: row => h('span', { style: 'font-family:var(--wb-mono);font-size:12px' }, row.method) },
    { title: 'URI', key: 'uri', width: 160, ellipsis: { tooltip: true }, render: row => h('span', { style: 'font-family:var(--wb-mono);font-size:12px' }, row.uri) },
    { title: '耗时', key: 'duration', width: 80, render: row => `${row.duration}ms` },
    { title: 'IP', key: 'ip', width: 140 },
    { title: '时间', key: 'createTime', width: 170, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
]

const reset = () => {
    searchLevel.value = null
    searchType.value = null
    getTableData()
}

const clearLogs = async () => {
    try {
        await showModel('清空后将删除所有日志记录，此操作不可恢复，是否确认清空?', 'warning', '警告')
        const e = await clearAllLogs()
        if (e.success == true) {
            showMessage('日志已清空', 'success')
            getTableData()
        } else {
            showMessage(e.message, 'warning')
        }
    } catch { /* 用户取消 */ }
}

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const total = ref(0)
const size = ref(10)

function getTableData() {
    tableLoading.value = true
    getLogPageList({
        current: current.value,
        size: size.value,
        level: searchLevel.value,
        type: searchType.value
    })
        .then((res) => {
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
</script>

<style scoped>
.monitor-field-label { color: var(--wb-muted); }
.filter-select { width: 154px; max-width: 100%; }
</style>
