import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getExternalSystems, createExternalSystem, updateExternalSystem, deleteExternalSystem, testExternalSystem } from '@/api/external'

export interface ExternalSystem {
  id: number
  name: string
  type: string
  baseUrl: string
  authConfig: any
  description: string
  status: number
}

export const useExternalSystemStore = defineStore('externalSystem', () => {
  const systems = ref<ExternalSystem[]>([])
  const loading = ref(false)

  const fetchSystems = async () => {
    loading.value = true
    try {
      const response = await getExternalSystems()
      systems.value = response.data || []
    } catch (error) {
      console.error('Failed to fetch external systems:', error)
    } finally {
      loading.value = false
    }
  }

  const saveSystem = async (system: any) => {
    loading.value = true
    try {
      if (system.id) {
        await updateExternalSystem(system.id, system)
      } else {
        await createExternalSystem(system)
      }
      await fetchSystems()
    } catch (error) {
      console.error('Failed to save external system:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  const removeSystem = async (id: number) => {
    loading.value = true
    try {
      await deleteExternalSystem(id)
      await fetchSystems()
    } catch (error) {
      console.error('Failed to delete external system:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  const testConnection = async (id: number) => {
    loading.value = true
    try {
      const response = await testExternalSystem(id)
      return response.data
    } catch (error) {
      console.error('Failed to test external system:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  return {
    systems,
    loading,
    fetchSystems,
    saveSystem,
    removeSystem,
    testConnection
  }
})
