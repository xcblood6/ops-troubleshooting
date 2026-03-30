import axios from 'axios'
import type { ApiResponse } from '@/types/common'
import type { ExternalSystem } from '@/types/external'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export const externalApi = {
  getExternalSystems(): Promise<ApiResponse<ExternalSystem[]>> {
    return api.get('/external-systems')
  },

  getExternalSystem(id: number): Promise<ApiResponse<ExternalSystem>> {
    return api.get(`/external-systems/${id}`)
  },

  createExternalSystem(data: Partial<ExternalSystem>): Promise<ApiResponse<ExternalSystem>> {
    return api.post('/external-systems', data)
  },

  updateExternalSystem(id: number, data: Partial<ExternalSystem>): Promise<ApiResponse<ExternalSystem>> {
    return api.put(`/external-systems/${id}`, data)
  },

  deleteExternalSystem(id: number): Promise<ApiResponse<void>> {
    return api.delete(`/external-systems/${id}`)
  },

  testConnection(id: number): Promise<ApiResponse<boolean>> {
    return api.post(`/external-systems/${id}/test`)
  }
}
