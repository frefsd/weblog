<template>
    <n-card :bordered="false" size="small">
        <n-data-table
            :columns="columns"
            :data="tableData"
            :loading="tableLoading"
            :bordered="false"
            :single-line="false"
            striped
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
</template>

<script setup>
import { ref, h } from 'vue'
import { NTag } from 'naive-ui'
import { getAlertPageList } from '@/api/admin/monitor'
import moment from 'moment'

const tableLoading = ref(false)
const tableData = ref([])
const current = ref(1)
const total = ref(0)
const size = ref(10)

function levelType(level) {
    if (level === 'ERROR') return 'error'
    if (level === 'WARN') return 'warning'
    return 'default'
}

const columns = [
    { title: '规则名称', key: 'ruleName', minWidth: 150, render: row => h('b', null, row.ruleName || row.ruleId) },
    { title: '日志级别', key: 'logLevel', width: 100, render: row => h(NTag, { size: 'small', type: levelType(row.logLevel) }, { default: () => row.logLevel }) },
    { title: '触发数量', key: 'triggerCount', width: 100, render: row => h('span', { style: 'color: var(--wb-danger); font-weight:600' }, row.triggerCount) },
    { title: '阈值', key: 'threshold', width: 70 },
    { title: '通知状态', key: 'notifyStatus', width: 100, render: row => h(NTag, { size: 'small', type: row.notifyStatus === 1 ? 'success' : 'error' }, { default: () => row.notifyStatus === 1 ? '已通知' : '未通知' }) },
    { title: '错误消息', key: 'errorMessage', minWidth: 240, ellipsis: { tooltip: true }, render: row => row.errorMessage || '-' },
    { title: '触发时间', key: 'createTime', width: 170, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
]

function getTableData() {
    tableLoading.value = true
    getAlertPageList({ current: current.value, size: size.value })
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
