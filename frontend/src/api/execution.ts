import axios from 'axios'
import type { ApiResponse, PageData } from '@/types/common'
import type { Execution, ExecutionRequest, NodeExecution, ExecutionListParams } from '@/types/execution'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000
})

export const executionApi = {
  startExecution(data: ExecutionRequest): Promise<ApiResponse<number>> {
    return api.post('/executions', data)
  },

  getExecution(id: number): Promise<ApiResponse<Execution>> {
    return api.get(`/executions/${id}`)
  },

  cancelExecution(id: number): Promise<ApiResponse<void>> {
    return api.post(`/executions/${id}/cancel`)
  },

  getExecutions(params?: ExecutionListParams): Promise<ApiResponse<PageData<Execution>>> {
    return api.get('/executions', { params })
  },

  getNodeExecutions(executionId: number): Promise<ApiResponse<NodeExecution[]>> {
    return api.get(`/executions/${executionId}/nodes`)
  }
}

export type { Execution, ExecutionRequest, NodeExecution }

// Named exports for convenience
export const getExecutions = executionApi.getExecutions
export const getExecution = executionApi.getExecution
export const startExecution = executionApi.startExecution
export const cancelExecution = executionApi.cancelExecution
export const getNodeExecutions = executionApi.getNodeExecutions
