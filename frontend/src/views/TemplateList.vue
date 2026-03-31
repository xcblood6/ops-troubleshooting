<template>
  <div class="template-list-page">
    <div class="page-header">
      <div class="header-title">
        <h1><folder-outlined /> 流程管理</h1>
        <p class="subtitle">管理和配置运维问题定位流程</p>
      </div>
      <div class="header-actions">
        <a-button type="primary" @click="handleCreate">
          <template #icon><plus-outlined /></template>
          新建流程
        </a-button>
        <a-button @click="importModalVisible = true">
          <template #icon><upload-outlined /></template>
          导入
        </a-button>
      </div>
    </div>

    <div class="search-bar">
      <a-select
        v-model:value="searchParams.category"
        placeholder="全部分类"
        allow-clear
        style="width: 160px"
        @change="loadTemplates"
      >
        <a-select-option value="订单问题">订单问题</a-select-option>
        <a-select-option value="性能问题">性能问题</a-select-option>
        <a-select-option value="网络问题">网络问题</a-select-option>
        <a-select-option value="数据库问题">数据库问题</a-select-option>
      </a-select>
      <a-input-search
        v-model:value="searchParams.keyword"
        placeholder="搜索流程名称或问题现象"
        allow-clear
        style="width: 320px"
        @search="loadTemplates"
        @pressEnter="loadTemplates"
      />
      <a-button @click="loadTemplates" :loading="loading">
        <template #icon><reload-outlined /></template>
        刷新
      </a-button>
    </div>

    <!-- Batch Actions Bar -->
    <div class="batch-actions-bar" v-if="selectedRowKeys.length > 0">
      <span class="selected-info">
        <check-circle-outlined style="color: #52c41a" />
        已选择 <strong>{{ selectedRowKeys.length }}</strong> 项
      </span>
      <a-popconfirm
        title="确定要删除选中的流程吗？"
        ok-text="删除"
        cancel-text="取消"
        @confirm="handleBatchDelete"
      >
        <a-button type="primary" danger :loading="batchDeleting">
          <template #icon><delete-outlined /></template>
          批量删除
        </a-button>
      </a-popconfirm>
      <a-button @click="clearSelection">取消选择</a-button>
    </div>

    <!-- Stats Summary -->
    <div class="stats-bar" v-if="!loading">
      <span class="stat">
        <database-outlined />
        共 <strong>{{ pagination.total }}</strong> 个流程
      </span>
      <span class="stat" v-if="searchParams.category || searchParams.keyword">
        <filter-outlined />
        筛选结果: <strong>{{ templates.length }}</strong> 个
      </span>
    </div>

    <a-table
      :data-source="templates"
      :columns="columns"
      :loading="loading"
      :pagination="pagination"
      :row-selection="rowSelection"
      row-key="id"
      @change="handleTableChange"
      :locale="{ emptyText: '暂无流程数据，点击「新建流程」开始创建' }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'name'">
          <div class="template-name">
            <span class="name-text">{{ record.name }}</span>
            <span class="name-id">#{{ record.id }}</span>
          </div>
        </template>
        <template v-else-if="column.dataIndex === 'category'">
          <a-tag v-if="record.category" color="blue">{{ record.category }}</a-tag>
          <span v-else class="text-muted">未分类</span>
        </template>
        <template v-else-if="column.dataIndex === 'description'">
          <span class="desc-text">{{ record.description || '-' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'problemSymptom'">
          <span class="symptom-text">{{ record.problemSymptom || '-' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'status'">
          <a-tag :color="record.status === 1 ? 'green' : 'default'">
            {{ record.status === 1 ? '启用' : '禁用' }}
          </a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'updateTime'">
          <span class="time-text">{{ formatTime(record.updateTime) }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'action'">
          <a-space>
            <a-tooltip title="编辑流程">
              <a-button type="link" size="small" @click="handleEdit(record)">
                <template #icon><edit-outlined /></template>
                编辑
              </a-button>
            </a-tooltip>
            <a-tooltip title="复制流程">
              <a-button type="link" size="small" @click="handleDuplicate(record)">
                <template #icon><copy-outlined /></template>
                复制
              </a-button>
            </a-tooltip>
            <a-popconfirm
              title="确定要删除这个流程吗？"
              ok-text="删除"
              cancel-text="取消"
              @confirm="handleDelete(record)"
              placement="left"
            >
              <a-tooltip title="删除流程">
                <a-button type="link" size="small" danger>
                  <template #icon><delete-outlined /></template>
                  删除
                </a-button>
              </a-tooltip>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal
      v-model:open="importModalVisible"
      title="导入流程"
      @ok="handleImport"
      ok-text="导入"
      cancel-text="取消"
    >
      <a-upload-dragger
        :before-upload="handleFileSelect"
        :show-upload-list="false"
        accept=".json"
      >
        <p class="ant-upload-drag-icon">
          <inbox-outlined />
        </p>
        <p class="ant-upload-text">点击或拖拽文件到此区域上传</p>
        <p class="ant-upload-hint">支持 .json 格式的流程文件</p>
      </a-upload-dragger>
      <div v-if="importFile" class="import-file-info">
        <a-tag color="blue">{{ importFile.name }}</a-tag>
        <span class="file-size">{{ formatFileSize(importFile.size) }}</span>
      </div>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  FolderOutlined,
  PlusOutlined,
  UploadOutlined,
  ReloadOutlined,
  FilterOutlined,
  DatabaseOutlined,
  EditOutlined,
  CopyOutlined,
  DeleteOutlined,
  InboxOutlined,
  CheckCircleOutlined
} from '@ant-design/icons-vue'
import type { FlowTemplate } from '@/types/template'
import { getTemplates, deleteTemplate, importTemplate, batchDeleteTemplates } from '@/api/template'

const router = useRouter()

const searchParams = reactive({
  category: undefined as string | undefined,
  keyword: ''
})

const columns = [
  { title: '流程名称', dataIndex: 'name', key: 'name', width: 200 },
  { title: '分类', dataIndex: 'category', key: 'category', width: 120 },
  { title: '描述', dataIndex: 'description', key: 'description', ellipsis: true },
  { title: '问题现象', dataIndex: 'problemSymptom', key: 'problemSymptom', ellipsis: true, width: 200 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 80 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 160 },
  { title: '操作', dataIndex: 'action', key: 'action', width: 220, fixed: 'right' as const }
]

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  pageSizeOptions: ['10', '20', '50'],
  showTotal: (total: number) => `共 ${total} 条`
})

const templates = ref<FlowTemplate[]>([])
const loading = ref(false)
const importModalVisible = ref(false)
const importFile = ref<File | null>(null)
const selectedRowKeys = ref<number[]>([])
const batchDeleting = ref(false)

const rowSelection = {
  selectedRowKeys: selectedRowKeys,
  onChange: (keys: number[]) => {
    selectedRowKeys.value = keys
  }
}

const formatTime = (time: string) => {
  if (!time) return '-'
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const formatFileSize = (bytes: number) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

const clearSelection = () => {
  selectedRowKeys.value = []
}

const handleTableChange = (pag: any) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadTemplates()
}

const loadTemplates = async () => {
  loading.value = true
  try {
    const response = await getTemplates()
    const result = response.data
    let data = Array.isArray(result?.data) ? result.data : (result?.data?.records || [])

    if (searchParams.category) {
      data = data.filter((t: FlowTemplate) => t.category === searchParams.category)
    }

    if (searchParams.keyword) {
      const keyword = searchParams.keyword.toLowerCase()
      data = data.filter((t: FlowTemplate) =>
        t.name.toLowerCase().includes(keyword) ||
        (t.problemSymptom && t.problemSymptom.toLowerCase().includes(keyword)) ||
        (t.description && t.description.toLowerCase().includes(keyword))
      )
    }

    templates.value = data
    pagination.total = Array.isArray(result?.data) ? data.length : (result?.data?.total || data.length)
  } catch (error) {
    console.error('加载流程列表失败:', error)
    message.error('加载流程列表失败')
  } finally {
    loading.value = false
  }
}

const handleCreate = () => {
  router.push('/templates/create')
}

const handleEdit = (template: FlowTemplate) => {
  router.push(`/editor/${template.id}`)
}

const handleDuplicate = (template: FlowTemplate) => {
  router.push({ path: '/templates/create', query: { duplicate: template.id } })
  message.info('正在加载模板数据...')
}

const handleDelete = async (template: FlowTemplate) => {
  try {
    await deleteTemplate(template.id)
    message.success('删除成功')
    loadTemplates()
  } catch (error) {
    message.error('删除失败')
  }
}

const handleBatchDelete = async () => {
  if (selectedRowKeys.value.length === 0) {
    message.warning('请至少选择一个流程')
    return
  }
  batchDeleting.value = true
  try {
    await batchDeleteTemplates(selectedRowKeys.value)
    message.success(`成功删除 ${selectedRowKeys.value.length} 个流程`)
    selectedRowKeys.value = []
    loadTemplates()
  } catch (error) {
    message.error('批量删除失败')
  } finally {
    batchDeleting.value = false
  }
}

const handleFileSelect = (file: File) => {
  importFile.value = file
  return false
}

const handleImport = async () => {
  if (!importFile.value) {
    message.warning('请选择文件')
    return
  }
  try {
    const text = await importFile.value.text()
    const data = JSON.parse(text)
    await importTemplate(data)
    message.success('导入成功')
    importModalVisible.value = false
    importFile.value = null
    loadTemplates()
  } catch (error) {
    message.error('导入失败，请检查文件格式')
  }
}

onMounted(() => {
  loadTemplates()
})
</script>

<style scoped>
.template-list-page {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;
}
.header-title h1 {
  margin: 0 0 8px 0;
  font-size: 24px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.subtitle {
  margin: 0;
  color: #666;
  font-size: 14px;
}
.header-actions {
  display: flex;
  gap: 12px;
}
.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}
.batch-actions-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
  padding: 12px;
  background: #e6f7ff;
  border-radius: 4px;
}
.selected-info {
  display: flex;
  align-items: center;
  gap: 8px;
}
.stats-bar {
  display: flex;
  gap: 24px;
  margin-bottom: 16px;
  padding: 8px 0;
}
.stat {
  font-size: 13px;
  color: #666;
  display: flex;
  align-items: center;
  gap: 6px;
}
.stat strong {
  color: #1890ff;
}
.template-name {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.name-text {
  font-weight: 500;
}
.name-id {
  font-size: 11px;
  color: #999;
}
.text-muted {
  color: #bfbfbf;
}
.desc-text, .symptom-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}
.time-text {
  font-size: 12px;
  color: #666;
}
.import-file-info {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.file-size {
  font-size: 12px;
  color: #999;
}
:deep(.ant-table) {
  background: #fff;
  border-radius: 8px;
}
:deep(.ant-table-thead > tr > th) {
  background: #fafafa;
  font-weight: 600;
}
:deep(.ant-table-tbody > tr:hover > td) {
  background: #f5f5f5;
}
:deep(.ant-empty) {
  padding: 48px 0;
}
:deep(.ant-btn-link) {
  padding: 0 8px;
}
</style>
