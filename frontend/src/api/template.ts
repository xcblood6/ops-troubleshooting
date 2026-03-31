import axios from 'axios'
import type { ApiResponse, PageData } from '@/types/common'
import type { FlowTemplate, TemplateCreateRequest, TemplateExport } from '@/types/template'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export const templateApi = {
  getTemplates(params?: {
    page?: number
    size?: number
    category?: string
    keyword?: string
  }): Promise<ApiResponse<PageData<FlowTemplate>>> {
    return api.get('/templates', { params })
  },

  getTemplate(id: number): Promise<ApiResponse<FlowTemplate>> {
    return api.get(`/templates/${id}`)
  },

  createTemplate(data: TemplateCreateRequest): Promise<ApiResponse<FlowTemplate>> {
    return api.post('/templates', data)
  },

  updateTemplate(id: number, data: TemplateCreateRequest): Promise<ApiResponse<FlowTemplate>> {
    return api.put(`/templates/${id}`, data)
  },

  deleteTemplate(id: number): Promise<ApiResponse<void>> {
    return api.delete(`/templates/${id}`)
  },

  batchDeleteTemplates(ids: number[]): Promise<ApiResponse<void>> {
    return api.delete('/templates/batch', { data: { ids } })
  },

  checkNameExists(name: string, excludeId?: number): Promise<ApiResponse<boolean>> {
    return api.get('/templates/check-name', { params: { name, excludeId } })
  },

  searchTemplates(keyword: string): Promise<ApiResponse<FlowTemplate[]>> {
    return api.get('/templates/search', { params: { keyword } })
  },

  exportTemplate(id: number): Promise<ApiResponse<TemplateExport>> {
    return api.get(`/templates/${id}/export`)
  },

  importTemplate(data: TemplateExport, name?: string): Promise<ApiResponse<FlowTemplate>> {
    return api.post('/templates/import', data, { params: { name } })
  },

  duplicateTemplate(id: number, name?: string): Promise<ApiResponse<FlowTemplate>> {
    return api.post(`/templates/${id}/duplicate`, null, { params: { name } })
  },

  getCategories(): Promise<ApiResponse<string[]>> {
    return api.get('/templates/categories')
  }
}

// Named exports for convenience
export const getTemplates = templateApi.getTemplates
export const getTemplate = templateApi.getTemplate
export const createTemplate = templateApi.createTemplate
export const updateTemplate = templateApi.updateTemplate
export const deleteTemplate = templateApi.deleteTemplate
export const batchDeleteTemplates = templateApi.batchDeleteTemplates
export const checkNameExists = templateApi.checkNameExists
export const exportTemplate = templateApi.exportTemplate
export const importTemplate = templateApi.importTemplate
export const duplicateTemplate = templateApi.duplicateTemplate
export const getCategories = templateApi.getCategories
