<template>
  <div class="history-container">
    <h1>执行历史</h1>

    <div class="filter-section">
      <a-select
        v-model:value="filterParams.templateId"
        placeholder="选择流程"
        allow-clear
        style="width: 200px"
        @change="loadExecutions"
      >
        <a-select-option v-for="t in templates" :key="t.id" :value="t.id">
          {{ t.name }}
        </a-select-option>
      </a-select>
      <a-select
        v-model:value="filterParams.status"
        placeholder="选择状态"
        allow-clear
        style="width: 120px"
        @change="loadExecutions"
      >
        <a-select-option value="RUNNING">运行中</a-select-option>
        <a-select-option value="SUCCESS">成功</a-select-option>
        <a-select-option value="FAILED">失败</a-select-option>
        <a-select-option value="CANCELLED">已取消</a-select-option>
      </a-select>
      <a-range-picker
        v-model:value="filterParams.timeRange"
        show-time
        format="YYYY-MM-DD HH:mm:ss"
        style="width: 400px"
        @change="loadExecutions"
      />
    </div>

    <div class="table-section">
      <a-table
        :data-source="executions"
        :columns="executionColumns"
        :loading="loading"
        :pagination="pagination"
        row-key="id"
        @change="handleTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'status'">
            <a-tag :color="getStatusColor(record.status)">
              {{ getStatusText(record.status) }}
            </a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'action'">
            <a-button type="link" size="small" @click="viewDetail(record.id)">
              查看详情
            </a-button>
          </template>
          <template v-else>
            {{ record[column.dataIndex] }}
          </template>
        </template>
      </a-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { executionApi } from '@/api/execution'
import { getTemplates } from '@/api/template'
import type { Execution } from '@/api/execution'
import type { FlowTemplate } from '@/types/template'

const router = useRouter()

const filterParams = reactive({
  templateId: undefined as number | undefined,
  status: undefined as string | undefined,
  timeRange: [] as any[]
})

const executionColumns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 80 },
  { title: '流程名称', dataIndex: 'templateName', key: 'templateName' },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '开始时间', dataIndex: 'startTime', key: 'startTime', width: 180 },
  { title: '结束时间', dataIndex: 'endTime', key: 'endTime', width: 180 },
  { title: '操作', dataIndex: 'action', key: 'action', width: 120 }
]

const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  pageSizeOptions: ['10', '20', '50']
})

const executions = ref<Execution[]>([])
const templates = ref<FlowTemplate[]>([])
const loading = ref(false)

const getStatusColor = (status: string) => {
  const colors: Record<string, string> = {
    RUNNING: 'blue',
    SUCCESS: 'green',
    FAILED: 'red',
    CANCELLED: 'default'
  }
  return colors[status] || 'default'
}

const getStatusText = (status: string) => {
  const texts: Record<string, string> = {
    RUNNING: '运行中',
    SUCCESS: '成功',
    FAILED: '失败',
    CANCELLED: '已取消'
  }
  return texts[status] || status
}

const handleTableChange = (pag: any) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  loadExecutions()
}

const loadTemplates = async () => {
  try {
    const response = await getTemplates()
    templates.value = response.data || []
  } catch (error) {
    console.error('Failed to load templates:', error)
  }
}

const loadExecutions = async () => {
  loading.value = true
  try {
    const response = await executionApi.getExecutions()
    // Handle both array response and paginated response
    let data = Array.isArray(response.data) ? response.data : (response.data?.records || [])

    // Filter by templateId
    if (filterParams.templateId) {
      data = data.filter((e: Execution) => e.templateId === filterParams.templateId)
    }

    // Filter by status
    if (filterParams.status) {
      data = data.filter((e: Execution) => e.status === filterParams.status)
    }

    // Filter by time range
    if (filterParams.timeRange && filterParams.timeRange.length === 2) {
      const start = new Date(filterParams.timeRange[0]).getTime()
      const end = new Date(filterParams.timeRange[1]).getTime()
      data = data.filter((e: Execution) => {
        const execTime = new Date(e.startTime).getTime()
        return execTime >= start && execTime <= end
      })
    }

    executions.value = data
    pagination.total = data.length
  } catch (error) {
    console.error('Failed to load executions:', error)
  } finally {
    loading.value = false
  }
}

const viewDetail = (id: number) => {
  router.push(`/execution/${id}`)
}

onMounted(() => {
  loadTemplates()
  loadExecutions()
})
</script>

<style scoped>
.history-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.filter-section {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
  background: #fff;
  padding: 16px;
  border-radius: 8px;
}

.table-section {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}
</style>
