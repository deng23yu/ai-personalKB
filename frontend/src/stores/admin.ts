import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api'

export interface AdminUser {
  id: string
  username: string
  email: string
  role: string
  status: string
  createdAt: string
}

export interface AdminDocument {
  id: string
  kbId: string
  kbName: string
  name: string
  size: number
  status: string
  chunkCount: number
  createdAt: string
}

export interface AdminDocTask {
  id: string
  documentId: string
  documentName: string
  status: string
  errorMessage: string
  createdAt: string
}

export interface AdminAiLog {
  id: string
  userId: string
  username: string
  question: string
  answer: string
  tokensUsed: number
  latencyMs: number
  createdAt: string
}

export interface AdminUsage {
  date: string
  userId: string
  username: string
  callCount: number
  tokenCount: number
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  items: T[]
}

export const useAdminStore = defineStore('admin', () => {
  const users = ref<AdminUser[]>([])
  const documents = ref<AdminDocument[]>([])
  const docTasks = ref<AdminDocTask[]>([])
  const aiLogs = ref<AdminAiLog[]>([])
  const usages = ref<AdminUsage[]>([])
  const loading = ref(false)

  async function fetchUsers(pageNo = 1, pageSize = 10) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<AdminUser>>(`/admin/users?pageNo=${pageNo}&pageSize=${pageSize}`)
      users.value = response.items || []
      return response
    } finally {
      loading.value = false
    }
  }

  async function updateUserStatus(userId: string, status: string) {
    await api.put(`/admin/users/${userId}/status`, { status })
    const user = users.value.find(u => u.id === userId)
    if (user) user.status = status
  }

  async function fetchDocuments(pageNo = 1, pageSize = 10) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<AdminDocument>>(`/admin/documents?pageNo=${pageNo}&pageSize=${pageSize}`)
      documents.value = response.items || []
      return response
    } finally {
      loading.value = false
    }
  }

  async function fetchDocTasks(pageNo = 1, pageSize = 10) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<AdminDocTask>>(`/admin/doc-tasks?pageNo=${pageNo}&pageSize=${pageSize}`)
      docTasks.value = response.items || []
      return response
    } finally {
      loading.value = false
    }
  }

  async function fetchAiLogs(pageNo = 1, pageSize = 10) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<AdminAiLog>>(`/admin/ai-logs?pageNo=${pageNo}&pageSize=${pageSize}`)
      aiLogs.value = response.items || []
      return response
    } finally {
      loading.value = false
    }
  }

  async function fetchUsages(pageNo = 1, pageSize = 10) {
    loading.value = true
    try {
      const response = await api.get<PageResponse<AdminUsage>>(`/admin/usages?pageNo=${pageNo}&pageSize=${pageSize}`)
      usages.value = response.items || []
      return response
    } finally {
      loading.value = false
    }
  }

  async function retryDocument(documentId: number) {
    await api.post(`/admin/documents/${documentId}/retry`, {})
  }

  return {
    users,
    documents,
    docTasks,
    aiLogs,
    usages,
    loading,
    fetchUsers,
    updateUserStatus,
    fetchDocuments,
    fetchDocTasks,
    fetchAiLogs,
    fetchUsages,
    retryDocument
  }
})
