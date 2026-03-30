<template>
  <div class="launcher-container">
    <h1>执行流程</h1>

    <div class="form-section">
      <a-form layout="vertical">
        <a-form-item label="选择流程">
          <a-select
            v-model:value="selectedTemplateId"
            placeholder="请选择要执行的流程"
            style="width: 100%"
            @change="handleTemplateChange"
          >
            <a-select-option
              v-for="item in templates"
              :key="item.id"
              :value="item.id"
            >
              {{ item.name }}
            </a-select-option>
          </a-select>
        </a-form-item>

        <a-form-item label="问题时段">
          <a-range-picker
            v-model:value="timeRange"
            type="datetimer"
            range-separator="至"
            style="width: 100%"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </a-form-item>

        <div v-if="selectedTemplate" class="params-section">
          <h3>输入参数</h3>
          <a-form-item label="服务名称">
            <a-input v-model:value="inputParams.serviceName" placeholder="如: order-service" />
          </a-form-item>
          <a-form-item label="实例IP">
            <a-input v-model:value="inputParams.instanceIp" placeholder="可选" />
          </a-form-item>
        </div>
      </a-form>
    </div>

    <div class="action-section">
      <a-button
        type="primary"
        size="large"
        :loading="loading"
        :disabled="!selectedTemplateId"
        @click="handleStartExecution"
      >
        开始执行
      </a-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import type { Dayjs } from 'dayjs'
import { startExecution } from '@/api/execution'
import { getTemplates } from '@/api/template'
import type { FlowTemplate } from '@/types/template'

const router = useRouter()

const selectedTemplateId = ref<number | null>(null)
const timeRange = ref<[Dayjs, Dayjs] | null>(null)
const inputParams = ref<Record<string, string>>({
  serviceName: '',
  instanceIp: ''
})

const templates = ref<FlowTemplate[]>([])
const selectedTemplate = ref<FlowTemplate | null>(null)
const loading = ref(false)

const handleTemplateChange = (value: number) => {
  selectedTemplateId.value = value
  selectedTemplate.value = templates.value.find(t => t.id === value) || null
}

const handleStartExecution = async () => {
  if (!selectedTemplateId.value) {
    message.warning('请选择流程')
    return
  }

  if (!timeRange.value || timeRange.value.length !== 2) {
    message.warning('请选择问题时段')
    return
  }

  loading.value = true
  try {
    const request = {
      templateId: selectedTemplateId.value,
      timeRangeStart: timeRange.value[0].format('YYYY-MM-DD HH:mm:ss'),
      timeRangeEnd: timeRange.value[1].format('YYYY-MM-DD HH:mm:ss'),
      params: inputParams.value
    }
    const response = await startExecution(request)
    message.success('执行已启动')
    router.push(`/execution/${response.data}`)
  } catch (error) {
    message.error('启动执行失败')
  } finally {
    loading.value = false
  }
}

const loadTemplates = async () => {
  try {
    const response = await getTemplates()
    templates.value = response.data.records || []
  } catch (error) {
    message.error('加载流程列表失败')
  }
}

onMounted(() => {
  loadTemplates()
})
</script>

<style scoped>
.launcher-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.form-section {
  margin-bottom: 20px;
}

.params-section {
  margin: 20px 0;
  padding: 15px;
  background: #fafafa;
  border-radius: 4px;
}

.action-section {
  text-align: center;
  margin-top: 30px;
}
</style>
