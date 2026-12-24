<template>
    <n-card :bordered="false" size="small" class="admin-filter-card">
        <n-form inline label-placement="top" @submit.prevent="getTableData">
            <n-form-item label="文章标题">
                <n-input v-model:value="searchTitle" placeholder="输入关键词" class="filter-input" clearable />
            </n-form-item>
            <n-form-item label="发布日期">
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
        <n-button type="primary" @click="showArticlePublishEditor">写文章</n-button>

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

    <!-- 写文章 / 编辑文章 -->
    <n-modal
        v-model:show="activeEditor"
        preset="card"
        :title="isArticleUpdateEditorShow ? '编辑文章' : '写文章'"
        style="width: 100vw; height: 100vh; max-width: 100vw; border-radius: 0;"
        :mask-closable="false"
    >
        <template #header-extra>
            <n-space>
                <n-button @click="closeEditor">取消</n-button>
                <n-button type="primary" :loading="isArticleUpdateEditorShow ? updateLoading : publishLoading"
                    @click="isArticleUpdateEditorShow ? updateSubmit() : onSubmit()">
                    {{ isArticleUpdateEditorShow ? '提交' : '发布' }}
                </n-button>
            </n-space>
        </template>
        <n-form ref="activeFormRef" :model="form" :rules="rules" label-placement="top">
            <n-form-item label="标题" path="title">
                <n-input v-model:value="form.title" autocomplete="off" maxlength="40" show-count clearable />
            </n-form-item>
            <n-form-item label="内容" path="content">
                <MdEditor v-model="form.content" :theme="isDark ? 'dark' : 'light'" @onUploadImg="onUploadImg" :editorId="isArticleUpdateEditorShow ? 'updateArticleEditor' : 'publishArticleEditor'" />
            </n-form-item>
            <n-form-item label="封面" path="titleImage">
                <label class="avatar-uploader">
                    <img v-if="form.titleImage" :src="form.titleImage" class="avatar" alt="文章封面" />
                    <span v-else class="avatar-uploader-icon">+</span>
                    <input type="file" accept="image/*" class="avatar-file-input" @change="handleTitleImageChange" />
                </label>
            </n-form-item>
            <n-form-item label="摘要" path="description">
                <n-input v-model:value="form.description" type="textarea" :autosize="{ minRows: 3, maxRows: 6 }" placeholder="请输入文章摘要" />
            </n-form-item>
            <n-form-item label="分类" path="categoryId">
                <n-select v-model:value="form.categoryId" :options="categories" clearable placeholder="请选择分类" />
            </n-form-item>
            <n-form-item label="标签" path="tags">
                <n-select
                    v-model:value="form.tags"
                    multiple
                    filterable
                    tag
                    remote
                    :options="options"
                    :loading="tagSelectLoading"
                    placeholder="输入或选择标签"
                    @search="remoteMethod"
                />
            </n-form-item>
        </n-form>
    </n-modal>
</template>

<script setup>
import { ref, reactive, computed, h } from 'vue'
import { NTag, NButton, NSpace } from 'naive-ui'
import { publishArticle, getArticlePageList, deleteArticle, getArticleDetail, updateArticle, toggleArticleTop } from '@/api/admin/article'
import { uploadFile } from '@/api/admin/file'
import MdEditor from 'md-editor-v3'
import { useTheme } from '@/composables/theme'
import 'md-editor-v3/lib/style.css'
import { showMessage, showModel } from '@/composables/util'
import { useRouter } from 'vue-router'
import { getCategorySelect } from '@/api/admin/category'
import { selectTags, getTagSelect } from '@/api/admin/tag'
import moment from 'moment'

const { isDark } = useTheme()
const router = useRouter()

const isArticlePublishEditorShow = ref(false)
const isArticleUpdateEditorShow = ref(false)
const activeEditor = computed({
    get: () => isArticlePublishEditorShow.value || isArticleUpdateEditorShow.value,
    set: (val) => { if (!val) closeEditor() },
})
const activeFormRef = computed(() => isArticleUpdateEditorShow.value ? updateArticleFormRef.value : publishArticleFormRef.value)

const tableLoading = ref(false)
const publishLoading = ref(false)
const updateLoading = ref(false)
const deletingId = ref(null)

const searchTitle = ref('')
const pickDate = ref(null)
const startDate = ref(null)
const endDate = ref(null)

const reset = () => {
    pickDate.value = null
    startDate.value = null
    endDate.value = null
    searchTitle.value = ''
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

const handleTitleImageChange = (event) => {
    const file = event.target.files?.[0]
    if (!file) return
    const formData = new FormData()
    formData.append('file', file)
    uploadFile(formData).then((e) => {
        if (e.success == false) {
            showMessage(e.message, 'warning')
            return
        }
        form.titleImage = e.data.url
        showMessage('文章题图上传成功', 'success')
    })
}

const form = reactive({
    id: null, title: '', content: '', titleImage: '', categoryId: null, tags: [], description: '',
})

const publishArticleFormRef = ref(null)
const updateArticleFormRef = ref(null)
const rules = {
    title: [
        { required: true, message: '请输入文章标题', trigger: 'blur' },
        { min: 1, max: 40, message: '文章标题要求大于1个字符，小于40个字符', trigger: 'blur' },
    ],
    content: [{ required: true, message: '请输入文章内容', trigger: 'blur' }],
    titleImage: [{ required: true, message: '请上传文章封面', trigger: 'change' }],
    categoryId: [{ required: true, message: '请选择文章分类', trigger: 'change', type: 'number' }],
    tags: [{ required: true, message: '请选择文章标签', trigger: 'change', type: 'array' }],
    description: [{ required: true, message: '请输入文章摘要', trigger: 'blur' }],
}

const resetArticleForm = () => {
    Object.assign(form, { id: null, title: '', content: '', titleImage: '', categoryId: null, tags: [], description: '' })
    publishArticleFormRef.value?.restoreValidation()
    updateArticleFormRef.value?.restoreValidation()
}

const closeEditor = () => {
    isArticlePublishEditorShow.value = false
    isArticleUpdateEditorShow.value = false
    resetArticleForm()
}

const showArticlePublishEditor = () => {
    resetArticleForm()
    isArticleUpdateEditorShow.value = false
    isArticlePublishEditorShow.value = true
}

const showArticleUpdateEditorShow = (row) => {
    resetArticleForm()
    isArticlePublishEditorShow.value = false
    isArticleUpdateEditorShow.value = true
    getArticleDetail(row.id).then((e) => {
        if (e.success == true) {
            Object.assign(form, {
                id: e.data.id, title: e.data.title, content: e.data.content,
                titleImage: e.data.titleImage, categoryId: e.data.categoryId,
                tags: e.data.tagIds, description: e.data.description,
            })
        } else {
            showMessage(e.message || '获取文章详情失败', 'warning')
            closeEditor()
        }
    })
}

const onUploadImg = async (files, callback) => {
    await Promise.all(files.map((file) => {
        const formData = new FormData()
        formData.append('file', file)
        return uploadFile(formData).then((res) => callback([res.data.url]))
    }))
}

const previewArticle = (row) => {
    const routeData = router.resolve({ name: 'ArticleDetail', params: { id: row.id } })
    window.open(routeData.href, '_blank')
}

const tableData = ref([])
const current = ref(1)
const total = ref(0)
const size = ref(10)

const columns = [
    {
        title: '标题', key: 'title', minWidth: 200, ellipsis: { tooltip: true },
        render: row => h('span', { class: 'title-cell' }, [
            row.isTop === 1 ? h(NTag, { size: 'small', type: 'warning', style: 'margin-right:4px;vertical-align:middle' }, { default: () => '置顶' }) : null,
            row.title,
        ]),
    },
    { title: '预览图', key: 'titleImage', width: 120, render: row => row.titleImage ? h('img', { src: row.titleImage, style: 'width:50px;border-radius:4px' }) : '-' },
    { title: '创建时间', key: 'createTime', width: 170, render: row => row.createTime ? moment(row.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' },
    {
        title: '操作', key: 'actions', width: 380,
        render: row => h(NSpace, { size: 6 }, () => [
            h(NButton, { size: 'small', type: row.isTop === 1 ? 'warning' : 'default', onClick: () => toggleTop(row) }, { default: () => row.isTop === 1 ? '已置顶' : '置顶' }),
            h(NButton, { size: 'small', onClick: () => showArticleUpdateEditorShow(row) }, { default: () => '编辑' }),
            h(NButton, { size: 'small', onClick: () => previewArticle(row) }, { default: () => '预览' }),
            h(NButton, { size: 'small', type: 'error', loading: deletingId.value === row.id, disabled: deletingId.value !== null && deletingId.value !== row.id, onClick: () => deleteArticleSubmit(row) }, { default: () => '删除' }),
        ]),
    },
]

function getTableData() {
    tableLoading.value = true
    getArticlePageList({
        current: current.value, size: size.value,
        startDate: startDate.value, endDate: endDate.value, searchTitle: searchTitle.value,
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

async function onSubmit() {
    if (publishLoading.value) return
    const { errors } = await publishArticleFormRef.value.validate()
    if (errors) return
    publishLoading.value = true
    try {
        const e = await publishArticle(form)
        if (e.success == false) {
            showMessage(e.message, 'warning')
            return
        }
        closeEditor()
        showMessage('发布成功', 'success')
        getTableData()
    } finally {
        publishLoading.value = false
    }
}

async function updateSubmit() {
    if (updateLoading.value) return
    const { errors } = await updateArticleFormRef.value.validate()
    if (errors) return
    updateLoading.value = true
    try {
        const e = await updateArticle(form)
        if (e.success == false) {
            showMessage(e.message, 'warning')
            return
        }
        closeEditor()
        showMessage('修改成功', 'success')
        getTableData()
    } finally {
        updateLoading.value = false
    }
}

async function deleteArticleSubmit(row) {
    try {
        await showModel('是否确认要删除该文章?', 'warning', '提示')
        deletingId.value = row.id
        const e = await deleteArticle(row.id)
        if (e.success == true) {
            showMessage('删除成功', 'success')
            getTableData()
        } else {
            showMessage(e.message, 'warning')
        }
    } catch { /* 用户取消 */ } finally {
        deletingId.value = null
    }
}

const toggleTop = (row) => {
    toggleArticleTop(row.id).then((e) => {
        if (e.success == true) {
            showMessage(row.isTop === 1 ? '已取消置顶' : '已置顶', 'success')
            getTableData()
        } else {
            showMessage(e.message || '操作失败', 'warning')
        }
    })
}

const categories = ref([])
getCategorySelect().then((e) => { categories.value = e.data })

const tagSelectLoading = ref(false)
const options = ref([])
getTagSelect().then((e) => { options.value = e.data })

const remoteMethod = (query) => {
    if (!query) return
    tagSelectLoading.value = true
    selectTags(query).then((e) => {
        if (e.success) options.value = e.data
    }).finally(() => { tagSelectLoading.value = false })
}
</script>

<style scoped>
.title-cell { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.avatar-uploader {
    display: flex; align-items: center; justify-content: center;
    width: 178px; height: 178px;
    border: 1px dashed var(--wb-line-strong); border-radius: 8px;
    cursor: pointer; overflow: hidden; background: var(--wb-raised);
}
.avatar-uploader:hover { border-color: var(--wb-accent); }
.avatar-file-input { display: none; }
.avatar { width: 100%; height: 100%; object-fit: cover; display: block; }
.avatar-uploader-icon { font-size: 36px; color: var(--wb-dim); }
</style>
