<template>
  <div class="result-container">
    <!-- Header -->
    <div class="result-header">
      <div class="status-info">
        <a-tag :color="executionStatus === 'SUCCESS' ? 'green' : executionStatus === 'FAILED' ? 'red' : 'blue'">
          {{ executionStatus }}
        </a-tag>
        <span class="time-info">
          执行时间: {{ formatTime(execution?.startTime) }} | 耗时: {{ duration }}
        </span>
      </div>
      <div class="header-actions">
        <a-button @click="$router.push('/execution')">返回列表</a-button>
        <a-button type="primary" @click="reExecute">重新执行</a-button>
      </div>
    </div>

    <!-- Progress -->
    <div class="progress-section">
      <h3>执行进度</h3>
      <div class="progress-flow">
        <div
          v-for="node in nodeExecutions"
          :key="node.nodeKey"
          class="progress-node"
          :class="{
            'success': node.status === 'SUCCESS',
            'failed': node.status === 'FAILED',
            'running': node.status === 'RUNNING'
          }"
        >
          <div class="node-icon">{{ getNodeIcon(node.status) }}</div>
          <div class="node-name">{{ node.nodeName }}</div>
        </div>
      </div>
    </div>

    <!-- Results -->
    <div class="results-section">
      <h3>采集结果</h3>
      <div class="results-grid">
        <div
          v-for="node in taskNodeExecutions"
          :key="node.nodeKey"
          class="result-card"
        >
          <div class="card-header">
            <h4>{{ node.nodeName }}</h4>
          </div>
          <div class="card-content">
            <div class="result-data" v-html="formatResultData(node)"></div>
          </div>
          <div v-if="node.experience" class="experience-section">
            <div class="experience-icon">💡</div>
            <div class="experience-text">{{ node.experience }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { getExecution } from '@/api/execution'

interface ExecutionData {
  id: number
  templateId: number
  status: string
  startTime: string
  endTime: string
  nodeExecutions: NodeExecution[]
}

interface NodeExecution {
  nodeKey: string
  nodeName: string
  nodeType: string
  status: string
  resultData: any
  experience: string
}

const route = useRoute()
const router = useRouter()
const execution = ref<ExecutionData | null>(null)
const nodeExecutions = ref<NodeExecution[]>([])
const loading = ref(true)
const ws = ref<WebSocket | null>(null)

const executionId = computed(() => route.params.id as string)

const executionStatus = computed(() => execution.value?.status || 'PENDING')

const duration = computed(() => {
  if (!execution.value?.startTime) return '-'
  const start = new Date(execution.value.startTime).getTime()
  const end = execution.value?.endTime ? new Date(execution.value.endTime).getTime() : Date.now()
  return `${Math.round((end - start) / 1000)}s`
})

const taskNodeExecutions = computed(() => {
  return nodeExecutions.value.filter(n => n.nodeType === 'TASK')
})

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

const getNodeIcon = (status: string) => {
  switch (status) {
    case 'SUCCESS': return '✓'
    case 'FAILED': return '✗'
    case 'RUNNING': return '▶'
    default: return '○'
  }
}

const formatResultData = (node: NodeExecution) => {
  if (!node.resultData) return '无数据'
  if (typeof node.resultData === 'object') {
    return `<pre>${JSON.stringify(node.resultData, null, 2)}</pre>`
  }
  return String(node.resultData)
}

const loadExecution = async () => {
  try {
    const response = await getExecution(Number(executionId.value))
    execution.value = response.data
    nodeExecutions.value = response.data.nodeExecutions || []
  } catch (error) {
    message.error('加载执行详情失败')
  } finally {
    loading.value = false
  }
}

const connectWebSocket = () => {
  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const wsUrl = `${protocol}//${location.hostname}:8080/ws/executions/${executionId.value}`
  ws.value = new WebSocket(wsUrl)

  ws.value.onmessage = (event) => {
    const data = JSON.parse(event.data)
    if (data.type === 'NODE_STATUS_CHANGE') {
      updateNodeStatus(data.data)
    }
  }

  ws.value.onclose = () => {
    console.log('WebSocket disconnected')
  }

  ws.value.onerror = (error) => {
    console.error('WebSocket error:', error)
  }
}

const updateNodeStatus = (data: NodeExecution) => {
  const index = nodeExecutions.value.findIndex(n => n.nodeKey === data.nodeKey)
  if (index !== -1) {
    nodeExecutions.value[index] = { ...nodeExecutions.value[index], ...data }
  } else {
    nodeExecutions.value.push(data)
  }
}

const reExecute = () => {
  if (execution.value?.templateId) {
    router.push(`/execution?templateId=${execution.value.templateId}`)
  }
}

onMounted(() => {
  loadExecution()
  connectWebSocket()
})

onUnmounted(() => {
  ws.value?.close()
})
</script>

<style scoped>
.result-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 20px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.status-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.time-info {
  color: #666;
  font-size: 14px;
}

.progress-section {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
}

.progress-flow {
  display: flex;
  align-items: center;
  overflow-x: auto;
  padding: 10px 0;
}

.progress-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 120px;
  padding: 10px;
  border-radius: 8px;
  background: #f5f5f5;
  margin-right: 10px;
}

.progress-node.success {
  background: #f6ffed;
}

.progress-node.failed {
  background: #fff2f0;
}

.progress-node.running {
  background: #e6f7ff;
}

.node-icon {
  font-size: 24px;
  margin-bottom: 5px;
}

.node-name {
  font-size: 12px;
  text-align: center;
}

.results-section {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(400px, 1fr));
  gap: 20px;
}

.result-card {
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  overflow: hidden;
}

.card-header {
  background: #fafafa;
  padding: 12px 16px;
  border-bottom: 1px solid #e8e8e8;
}

.card-header h4 {
  margin: 0;
}

.card-content {
  padding: 16px;
  max-height: 300px;
  overflow-y: auto;
}

.result-data {
  font-family: monospace;
  font-size: 12px;
}

.result-data pre {
  margin: 0;
  white-space: pre-wrap;
}

.experience-section {
  display: flex;
  gap: 10px;
  padding: 12px 16px;
  background: #fffbe6;
  border-top: 1px solid #e8e8e8;
}

.experience-icon {
  font-size: 16px;
}

.experience-text {
  font-size: 12px;
  color: #666;
  line-height: 1.5;
}
</style>
