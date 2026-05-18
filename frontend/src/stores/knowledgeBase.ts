import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api'

export interface KnowledgeBase {
  id: string
  name: string
  description?: string
  visibility: string
  status: string
  documentCount: number
  questionCount: number
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  items: T[]
}

export const useKnowledgeBaseStore = defineStore('kb', () => {
  const knowledgeBases = ref<KnowledgeBase[]>([])
  const currentKB = ref<KnowledgeBase | null>(null)
  const loading = ref(false)

  async function fetchKnowledgeBases() {
    loading.value = true
    try {
      const response = await api.get<PageResponse<KnowledgeBase>>('/kbs')
      knowledgeBases.value = response.items || []
      return response.items || []
    } finally {
      loading.value = false
    }
  }

  async function createKnowledgeBase(data: { name: string; description?: string }) {
    const response = await api.post<KnowledgeBase>('/kbs', data)
    await fetchKnowledgeBases()
    return response
  }

  async function deleteKnowledgeBase(id: string) {
    await api.delete(`/kbs/${id}`)
    knowledgeBases.value = knowledgeBases.value.filter(kb => kb.id !== id)
    if (currentKB.value?.id === id) {
      currentKB.value = null
    }
  }

  function setCurrentKB(kb: KnowledgeBase | null) {
    currentKB.value = kb
  }

  return {
    knowledgeBases,
    currentKB,
    loading,
    fetchKnowledgeBases,
    createKnowledgeBase,
    deleteKnowledgeBase,
    setCurrentKB
  }
})
