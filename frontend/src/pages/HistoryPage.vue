<template>
  <div class="history-page">
    <header class="page-header">
      <h1 class="page-title">历史记录</h1>
      <p class="page-subtitle">查看和管理您的问答历史</p>
    </header>

    <div class="history-content">
      <div v-if="chatStore.loading" class="loading-state">
        <div class="loading-spinner"></div>
        <span>加载中...</span>
      </div>

      <div v-else-if="chatStore.sessions.length === 0" class="empty-state">
        <div class="empty-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
            <circle cx="12" cy="12" r="10"/>
            <polyline points="12,6 12,12 16,14"/>
          </svg>
        </div>
        <h3>暂无历史记录</h3>
        <p>开始智能问答后，对话将显示在这里</p>
      </div>

      <div v-else class="sessions-list">
        <div
          v-for="session in chatStore.sessions"
          :key="session.id"
          class="session-card"
          @click="viewSession(session)"
        >
          <div class="session-header">
            <h3 class="session-title">{{ session.title || '未命名会话' }}</h3>
            <button
              class="delete-btn"
              @click.stop="deleteSession(session.id)"
              title="删除"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="3,6 5,6 21,6"/>
                <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
              </svg>
            </button>
          </div>
          <div class="session-meta">
            <span class="session-kb">知识库 #{{ session.knowledgeBaseId }}</span>
            <span class="session-msg-count">{{ session.messageCount }} 条消息</span>
            <span class="session-date">{{ formatDate(session.updatedAt) }}</span>
          </div>
          <div class="session-preview">
            {{ session.lastMessage || '暂无消息' }}
          </div>
        </div>
      </div>
    </div>

    <Teleport to="body">
      <div v-if="selectedSession" class="modal-overlay" @click.self="selectedSession = null">
        <div class="modal session-modal">
          <div class="modal-header">
            <h2>{{ selectedSession.title || '会话详情' }}</h2>
            <button class="modal-close" @click="selectedSession = null">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="18" y1="6" x2="6" y2="18"/>
                <line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>
          <div class="messages-list">
            <div
              v-for="(msg, index) in sessionMessages"
              :key="index"
              class="message"
              :class="msg.role"
            >
              <div class="message-avatar">
                <svg v-if="msg.role === 'user'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/>
                  <circle cx="12" cy="7" r="4"/>
                </svg>
                <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <polygon points="12,2 15.09,8.26 22,9.27 17,14.14 18.18,21.02 12,17.77 5.82,21.02 7,14.14 2,9.27 8.91,8.26"/>
                </svg>
              </div>
              <div class="message-content">
                <div class="message-text" v-html="renderMarkdown(msg.content)"></div>
                <div v-if="msg.references && msg.references.length > 0" class="references">
                  <h4>引用来源</h4>
                  <div
                    v-for="ref in msg.references"
                    :key="ref.chunkId"
                    class="reference-item"
                  >
                    <span class="ref-title">{{ ref.documentName }}</span>
                    <span class="ref-preview">{{ ref.content }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { marked } from 'marked'
import { useChatHistoryStore, type ChatSession, type ChatMessage } from '@/stores/chatHistory'
import { formatDate } from '@/utils/format'

const chatStore = useChatHistoryStore()

const selectedSession = ref<ChatSession | null>(null)
const sessionMessages = ref<ChatMessage[]>([])

function renderMarkdown(text: string): string {
  return marked(text) as string
}

async function viewSession(session: ChatSession) {
  selectedSession.value = session
  sessionMessages.value = await chatStore.fetchMessages(session.id)
}

async function deleteSession(id: string) {
  if (!confirm('确定要删除这个会话吗？')) return
  await chatStore.deleteSession(id)
}

onMounted(() => {
  chatStore.fetchSessions()
})
</script>

<style scoped>
.history-page {
  padding: var(--space-6);
  max-width: 900px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: var(--space-6);
}

.page-title {
  font-size: var(--text-2xl);
  font-weight: 700;
  letter-spacing: -0.02em;
  margin-bottom: var(--space-2);
}

.page-subtitle {
  color: var(--color-text-secondary);
}

.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-16);
  color: var(--color-text-secondary);
}

.loading-spinner {
  width: 32px;
  height: 32px;
  border: 3px solid var(--color-border);
  border-top-color: var(--color-accent);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.empty-state {
  text-align: center;
  padding: var(--space-16);
  background: var(--color-bg-surface);
  border: 1px dashed var(--color-border);
  border-radius: var(--radius-lg);
}

.empty-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto var(--space-4);
  color: var(--color-text-tertiary);
}

.empty-icon svg {
  width: 100%;
  height: 100%;
}

.empty-state h3 {
  font-size: var(--text-lg);
  font-weight: 600;
  margin-bottom: var(--space-2);
}

.empty-state p {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.sessions-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.session-card {
  padding: var(--space-5);
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.session-card:hover {
  border-color: var(--color-primary-light);
  box-shadow: var(--shadow-sm);
}

.session-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-3);
}

.session-title {
  font-size: var(--text-base);
  font-weight: 600;
}

.delete-btn {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
  transition: all var(--transition-fast);
}

.delete-btn:hover {
  background: var(--color-bg-hover);
  color: var(--color-error);
}

.delete-btn svg {
  width: 16px;
  height: 16px;
}

.session-meta {
  display: flex;
  gap: var(--space-3);
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
  margin-bottom: var(--space-3);
}

.session-kb {
  color: var(--color-accent);
}

.session-preview {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: var(--z-modal);
  padding: var(--space-6);
}

.modal {
  width: 100%;
  max-width: 700px;
  max-height: 80vh;
  background: var(--color-bg-surface);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-xl);
  display: flex;
  flex-direction: column;
  animation: modalSlide 0.3s ease-out;
}

@keyframes modalSlide {
  from {
    opacity: 0;
    transform: translateY(-20px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-5) var(--space-6);
  border-bottom: 1px solid var(--color-border-light);
}

.modal-header h2 {
  font-size: var(--text-lg);
  font-weight: 600;
}

.modal-close {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
  transition: all var(--transition-fast);
}

.modal-close:hover {
  background: var(--color-bg-hover);
  color: var(--color-text-primary);
}

.modal-close svg {
  width: 18px;
  height: 18px;
}

.messages-list {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-6);
}

.message {
  display: flex;
  gap: var(--space-4);
  margin-bottom: var(--space-6);
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message.user .message-avatar {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.message.assistant .message-avatar {
  background: var(--color-accent);
  color: var(--color-text-inverse);
}

.message-avatar svg {
  width: 18px;
  height: 18px;
}

.message-content {
  max-width: 80%;
}

.message.user .message-content {
  text-align: right;
}

.message-text {
  padding: var(--space-4);
  border-radius: var(--radius-lg);
  line-height: var(--leading-relaxed);
}

.message.user .message-text {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.message.assistant .message-text {
  background: var(--color-bg-hover);
}

.references {
  margin-top: var(--space-4);
  padding: var(--space-4);
  background: var(--color-bg-hover);
  border-radius: var(--radius-md);
}

.references h4 {
  font-size: var(--text-xs);
  font-weight: 600;
  color: var(--color-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: var(--space-3);
}

.reference-item {
  padding: var(--space-3);
  background: var(--color-bg-surface);
  border-radius: var(--radius-sm);
  margin-bottom: var(--space-2);
}

.ref-title {
  display: block;
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-accent);
  margin-bottom: var(--space-1);
}

.ref-preview {
  display: block;
  font-size: var(--text-xs);
  color: var(--color-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
