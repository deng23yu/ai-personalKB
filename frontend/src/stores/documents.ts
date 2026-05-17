import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api'

export interface Document {
  id: string
  knowledgeBaseId: string
  filename: string
  fileSize: number
  status: string
  chunkCount: number
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  items: T[]
}

export const useDocumentStore = defineStore('documents', () => {
  const documents = ref<Document[]>([])
  const loading = ref(false)
  const uploading = ref(false)

  async function fetchDocuments(kbId: string) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<Document>>(`/kbs/${kbId}/documents`)
      documents.value = response.items || []
      return response.items || []
    } finally {
      loading.value = false
    }
  }

  async function uploadDocument(kbId: string, file: File) {
    uploading.value = true
    try {
      const formData = new FormData()
      formData.append('file', file)

      const response = await api.post<Document>(
        `/kbs/${kbId}/documents`,
        formData
      )
      // Refresh the documents list to get full document info
      await fetchDocuments(kbId)
      return response
    } finally {
      uploading.value = false
    }
  }

  async function deleteDocument(kbId: string, documentId: string) {
    await api.delete(`/kbs/${kbId}/documents/${documentId}`)
    documents.value = documents.value.filter(d => d.id !== documentId)
  }

  async function retryDocument(kbId: string, documentId: string) {
    const response = await api.post<Document>(
      `/kbs/${kbId}/documents/${documentId}/retry`,
      {}
    )
    const index = documents.value.findIndex(d => d.id === documentId)
    if (index !== -1) {
      documents.value[index] = response
    }
    return response
  }

  return {
    documents,
    loading,
    uploading,
    fetchDocuments,
    uploadDocument,
    deleteDocument,
    retryDocument
  }
})
