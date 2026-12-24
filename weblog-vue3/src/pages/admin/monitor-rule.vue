<template>
    <n-card :bordered="false" size="small">
        <n-button type="primary" @click="openRuleDialog()">新增规则</n-button>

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
    </n-card>

    <n-modal
        v-model:show="isRuleDialogShow"
        preset="card"
        :title="editingRule ? '编辑告警规则' : '新增告警规则'"
        style="width: min(560px, calc(100vw - 32px))"
        :mask-closable="false"
    >
        <n-form ref="formRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="规则名称" path="name">
                <n-input v-model:value="form.name" placeholder="例如：错误过多告警" maxlength="20" show-count clearable />
            </n-form-item>
            <n-grid :cols="2" :x-gap="16">
                <n-gi>
                    <n-form-item label="监控级别" path="logLevel">
                        <n-select v-model:value="form.logLevel" :options="levelOptions" />
                    </n-form-item>
                </n-gi>
                <n-gi>
                    <n-form-item label="时间窗口（分钟）" path="timeWindow">
                        <n-input-number v-model:value="form.timeWindow" :min="1" :max="1440" class="w-full" />
                    </n-form-item>
                </n-gi>
            </n-grid>
            <n-grid :cols="2" :x-gap="16">
                <n-gi>
                    <n-form-item label="触发阈值" path="threshold">
                        <n-input-number v-model:value="form.threshold" :min="1" :max="99999" class="w-full" />
                    </n-form-item>
                </n-gi>
                <n-gi>
                    <n-form-item label="启用状态">
                        <div class="flex items-center gap-3 min-h-11">
                            <n-switch v-model:value="form.status" :checked-value="1" :unchecked-value="0" />
                            <span class="text-sm text-gray-500">{{ form.status === 1 ? '已启用' : '已禁用' }}</span>
                        </div>
                    </n-form-item>
                </n-gi>
            </n-grid>
        </n-form>
        <template #footer>
            <div class="flex justify-end gap-2">
                <n-button @click="isRuleDialogShow = false">取消</n-button>
                <n-button type="primary" @click="saveRuleSubmit">保存</n-button>
            </div>
        </template>
    </n-modal>
</template>

<script setup>
import { ref, reactive, h } from 'vue'
import { NTag, NSpace, NButton, NSwitch } from 'naive-ui'
import { getRuleList, saveRule, deleteRule } from '@/api/admin/monitor'
import { showMessage, showModel } from '@/composables/util'
import moment from 'moment'

const isRuleDialogShow = ref(false)
const editingRule = ref(null)
const formRef = ref(null)
const levelOptions = ['ERROR', 'WARN', 'INFO'].map(v => ({ label: v, value: v }))
const levelType = (level) => level === 'ERROR' ? 'error' : level === 'WARN' ? 'warning' : 'default'

const form = reactive({
    name: '',
    logLevel: 'ERROR',
    timeWindow: 5,
    threshold: 5,
    status: 1,
})

const rules = {
    name: [
        { required: true, message: '请输入规则名称', trigger: 'blur' },
        { min: 1, max: 20, message: '规则名称长度在 1 到 20 个字符', trigger: 'blur' },
    ],
    logLevel: [{ required: true, message: '请选择监控级别', trigger: 'change' }],
    timeWindow: [{ required: true, type: 'number', message: '请输入时间窗口', trigger: 'blur' }],
    threshold: [{ required: true, type: 'number', message: '请输入触发阈值', trigger: 'blur' }],
}

const columns = [
    { title: '规则名称', key: 'name', minWidth: 160 },
    { title: '监控级别', key: 'logLevel', width: 100, render: row => h(NTag, { size: 'small', type: levelType(row.logLevel) }, { default: () => row.logLevel }) },
    { title: '时间窗口', key: 'timeWindow', width: 120, render: row => `${row.timeWindow} 分钟` },
    { title: '阈值', key: 'threshold', width: 80, render: row => [h('b', null, row.threshold), ' 条'] },
    { title: '状态', key: 'status', width: 90, render: row => h(NSwitch, { value: row.status, checkedValue: 1, uncheckedValue: 0, 'onUpdate:value': val => handleStatusChange(row, val) }) },
    { title: '更新时间', key: 'updateTime', width: 170, render: row => row.updateTime ? moment(row.updateTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
    {
        title: '操作', key: 'actions', width: 180,
        render: row => h(NSpace, { size: 6 }, () => [
            h(NButton, { size: 'small', type: 'primary', onClick: () => openRuleDialog(row) }, { default: () => '编辑' }),
            h(NButton, { size: 'small', type: 'error', onClick: () => deleteRuleSubmit(row) }, { default: () => '删除' }),
        ]),
    },
]

function openRuleDialog(row) {
    if (row) {
        editingRule.value = row
        Object.assign(form, { name: row.name, logLevel: row.logLevel, timeWindow: row.timeWindow, threshold: row.threshold, status: row.status })
    } else {
        editingRule.value = null
        Object.assign(form, { name: '', logLevel: 'ERROR', timeWindow: 5, threshold: 5, status: 1 })
    }
    isRuleDialogShow.value = true
}

async function saveRuleSubmit() {
    const { errors } = await formRef.value.validate()
    if (errors) return

    const data = {
        name: form.name,
        logLevel: form.logLevel,
        timeWindow: form.timeWindow,
        threshold: form.threshold,
        status: form.status,
    }
    if (editingRule.value) data.id = editingRule.value.id

    const e = await saveRule(data)
    if (e.success == false) {
        showMessage(e.message, 'warning')
        return
    }
    showMessage(editingRule.value ? '更新成功' : '添加成功', 'success')
    isRuleDialogShow.value = false
    getTableData()
}

function handleStatusChange(row, val) {
    saveRule({
        id: row.id,
        name: row.name,
        logLevel: row.logLevel,
        timeWindow: row.timeWindow,
        threshold: row.threshold,
        status: val,
    }).then((e) => {
        if (e.success == false) {
            row.status = val === 1 ? 0 : 1
            showMessage(e.message, 'warning')
        }
    })
}

const tableLoading = ref(false)
const tableData = ref([])

function getTableData() {
    tableLoading.value = true
    getRuleList()
        .then((res) => {
            if (res.success == true) tableData.value = res.data
        }).finally(() => {
            tableLoading.value = false
        })
}
getTableData()

async function deleteRuleSubmit(row) {
    try {
        await showModel('是否确认要删除该规则?', 'warning', '提示')
        const e = await deleteRule(row.id)
        if (e.success == true) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(e.message, 'warning')
        }
    } catch { /* 用户取消 */ }
}
</script>

<style scoped>
.w-full { width: 100%; }
</style>
