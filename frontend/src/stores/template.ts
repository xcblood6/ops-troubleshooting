import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { FlowTemplate } from '@/types/template'
import { getTemplates, getTemplate, createTemplate, updateTemplate, deleteTemplate } from '@/api/template'

export const useTemplateStore = defineStore('template', () => {
  const templates = ref<FlowTemplate[]>([])
  const currentTemplate = ref<FlowTemplate | null>(null)
  const loading = ref(false)

  const fetchTemplates = async () => {
    loading.value = true
    try {
      const response = await getTemplates()
      // Handle both array response and paginated response
      templates.value = Array.isArray(response.data) ? response.data : (response.data?.records || [])
    } catch (error) {
      console.error('Failed to fetch templates:', error)
    } finally {
      loading.value = false
    }
  }

  const fetchTemplate = async (id: number) => {
    loading.value = true
    try {
      const response = await getTemplate(id)
      currentTemplate.value = response.data
    } catch (error) {
      console.error('Failed to fetch template:', error)
    } finally {
      loading.value = false
    }
  }

  const saveTemplate = async (template: any) => {
    loading.value = true
    try {
      if (template.id) {
        await updateTemplate(template.id, template)
      } else {
        await createTemplate(template)
      }
      await fetchTemplates()
    } catch (error) {
      console.error('Failed to save template:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  const removeTemplate = async (id: number) => {
    loading.value = true
    try {
      await deleteTemplate(id)
      await fetchTemplates()
    } catch (error) {
      console.error('Failed to delete template:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  return {
    templates,
    currentTemplate,
    loading,
    fetchTemplates,
    fetchTemplate,
    saveTemplate,
    removeTemplate
  }
})
