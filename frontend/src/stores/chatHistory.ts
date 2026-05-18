import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api'

export interface ChatMessage {
  id: string
  role: string
  content: string
  references?: Reference[]
  totalTokens?: number
  latencyMs?: number
  createdAt: string
}

export interface Reference {
  chunkId: string
  documentName: string
  content: string
  score: number
}

export interface ChatSession {
  id: string
  knowledgeBaseId: string
  title: string
  lastMessage: string
  messageCount: number
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  items: T[]
}

export const useChatHistoryStore = defineStore('chatHistory', () => {
  const sessions = ref<ChatSession[]>([])
  const loading = ref(false)

  async function fetchSessions() {
    loading.value = true
    try {
      const response = await api.get<PageResponse<ChatSession>>('/chats')
      sessions.value = response.items || []
      return response.items || []
    } finally {
      loading.value = false
    }
  }

  async function fetchMessages(sessionId: string) {
    const response = await api.get<PageResponse<ChatMessage>>(`/chats/${sessionId}/messages`)
    return response.items || []
  }

  async function deleteSession(sessionId: string) {
    await api.delete(`/chats/${sessionId}`)
    sessions.value = sessions.value.filter(s => s.id !== sessionId)
  }

  return {
    sessions,
    loading,
    fetchSessions,
    fetchMessages,
    deleteSession
  }
})
