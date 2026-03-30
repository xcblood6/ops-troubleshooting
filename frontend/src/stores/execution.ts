import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getExecutions, getExecution, startExecution, cancelExecution } from '@/api/execution'

export interface FlowExecution {
  id: number
  templateId: number
  templateName: string
  status: string
  timeRangeStart: string
  timeRangeEnd: string
  inputParams: any
  startTime: string
  endTime: string
  errorMessage: string
}

export interface NodeExecution {
  id: number
  executionId: number
  nodeId: number
  nodeKey: string
  nodeName: string
  nodeType: string
  experience: string
  status: string
  resultData: any
  errorMessage: string
  startTime: string
  endTime: string
}

export const useExecutionStore = defineStore('execution', () => {
  const executions = ref<FlowExecution[]>([])
  const currentExecution = ref<FlowExecution | null>(null)
  const nodeExecutions = ref<NodeExecution[]>([])
  const loading = ref(false)

  const fetchExecutions = async () => {
    loading.value = true
    try {
      const response = await getExecutions()
      // Handle both array response and paginated response
      executions.value = Array.isArray(response.data) ? response.data : (response.data?.records || [])
    } catch (error) {
      console.error('Failed to fetch executions:', error)
    } finally {
      loading.value = false
    }
  }

  const fetchExecution = async (id: number) => {
    loading.value = true
    try {
      const response = await getExecution(id)
      currentExecution.value = response.data
    } catch (error) {
      console.error('Failed to fetch execution:', error)
    } finally {
      loading.value = false
    }
  }

  const executeFlow = async (templateId: number, params: any) => {
    loading.value = true
    try {
      const response = await startExecution(templateId, params)
      currentExecution.value = response.data
      return response.data
    } catch (error) {
      console.error('Failed to start execution:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  const cancelFlow = async (id: number) => {
    loading.value = true
    try {
      await cancelExecution(id)
      if (currentExecution.value?.id === id) {
        currentExecution.value = null
      }
    } catch (error) {
      console.error('Failed to cancel execution:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  return {
    executions,
    currentExecution,
    nodeExecutions,
    loading,
    fetchExecutions,
    fetchExecution,
    executeFlow,
    cancelFlow
  }
})
