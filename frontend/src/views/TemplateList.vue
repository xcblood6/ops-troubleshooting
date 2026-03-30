<template>
  <div class="template-list-page">
    <div class="page-header">
      <h1>流程管理</h1>
      <div class="header-actions">
        <a-button type="primary" @click="handleCreate">新建流程</a-button>
        <a-button @click="importModalVisible = true">导入</a-button>
      </div>
    </div>

    <div class="search-bar">
      <a-select
        v-model:value="searchParams.category"
        placeholder="分类"
        allow-clear
        style="width: 200px"
        @change="loadTemplates"
      >
        <a-select-option value="订单问题">订单问题</a-select-option>
        <a-select-option value="性能问题">性能问题</a-select-option>
        <a-select-option value="网络问题">网络问题</a-select-option>
        <a-select-option value="数据库问题">数据库问题</a-select-option>
      </a-select>
      <a-input
        v-model:value="searchParams.keyword"
        placeholder="搜索流程名称或问题现象"
        allow-clear
        style="width: 300px"
        @pressEnter="loadTemplates"
      />
      <a-button type="primary" @click="loadTemplates">搜索</a-button>
    </div>

    <a-table
      :data-source="templates"
      :columns="columns"
      :loading="loading"
      :pagination="pagination"
      row-key="id"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'status'">
          <a-tag :color="record.status === 1 ? 'green' : 'default'">
            {{ record.status === 1 ? '启用' : '禁用' }}
          </a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="handleEdit(record)">编辑</a-button>
            <a-button type="link" size="small" @click="handleDuplicate(record)">复制</a-button>
            <a-button type="link" size="small" danger @click="handleDelete(record)">删除</a-button>
          </a-space>
        </template>
        <template v-else>
          {{ record[column.dataIndex] }}
        </template>
      </template>
    </a-table>

    <a-modal
      v-model:open="importModalVisible"
      title="导入流程"
      @ok="handleImport"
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
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import { InboxOutlined } from '@ant-design/icons-vue'
import type { FlowTemplate } from '@/types/template'
import { getTemplates, deleteTemplate, importTemplate } from '@/api/template'

const router = useRouter()

const searchParams = reactive({
  category: undefined as string | undefined,
  keyword: ''
})

const columns = [
  { title: '流程名称', dataIndex: 'name', key: 'name' },
  { title: '分类', dataIndex: 'category', key: 'category', width: 120 },
  { title: '描述', dataIndex: 'description', key: 'description' },
  { title: '问题现象', dataIndex: 'problemSymptom', key: 'problemSymptom' },
  { title: '状态', dataIndex: 'status', key: 'status', width: 80 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 180 },
  { title: '操作', dataIndex: 'action', key: 'action', width: 200 }
]

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  pageSizeOptions: ['10', '20', '50']
})

const templates = ref<FlowTemplate[]>([])
const loading = ref(false)
const importModalVisible = ref(false)
const importFile = ref<File | null>(null)

const handleTableChange = (pag: any) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadTemplates()
}

const loadTemplates = async () => {
  loading.value = true
  try {
    const response = await getTemplates()
    // Handle both array response and paginated response
    let data = Array.isArray(response.data) ? response.data : (response.data?.records || [])
    if (searchParams.category) {
      data = data.filter((t: FlowTemplate) => t.category === searchParams.category)
    }
    if (searchParams.keyword) {
      const keyword = searchParams.keyword.toLowerCase()
      data = data.filter((t: FlowTemplate) =>
        t.name.toLowerCase().includes(keyword) ||
        (t.problemSymptom && t.problemSymptom.toLowerCase().includes(keyword))
      )
    }
    templates.value = data
    pagination.total = data.length
  } catch (error) {
    message.error('加载流程列表失败')
  } finally {
    loading.value = false
  }
}

const handleCreate = () => {
  router.push('/templates/create')
}

const handleEdit = (template: FlowTemplate) => {
  router.push(`/templates/edit/${template.id}`)
}

const handleDuplicate = async (template: FlowTemplate) => {
  try {
    const newTemplate = {
      ...template,
      name: `${template.name} (副本)`,
      id: undefined
    }
    message.success('复制成功，请手动保存')
    router.push({ path: '/templates/create', query: { duplicate: template.id } })
  } catch (error) {
    message.error('复制失败')
  }
}

const handleDelete = (template: FlowTemplate) => {
  Modal.confirm({
    title: '确认删除',
    content: `确定要删除流程"${template.name}"吗？`,
    okText: '删除',
    cancelText: '取消',
    onOk: async () => {
      try {
        await deleteTemplate(template.id)
        message.success('删除成功')
        loadTemplates()
      } catch (error) {
        message.error('删除失败')
      }
    }
  })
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
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h1 {
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 8px;
}

.search-bar {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}
</style>
