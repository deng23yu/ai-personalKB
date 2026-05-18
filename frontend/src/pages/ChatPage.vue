<template>
  <div class="chat-page">
    <div class="chat-container">
      <div class="chat-sidebar">
        <div class="sidebar-header">
          <h2 class="sidebar-title">知识库</h2>
          <select v-model="selectedKBId" class="kb-select" @change="onKBChange">
            <option :value="null" disabled>选择知识库</option>
            <option v-for="kb in kbStore.knowledgeBases" :key="kb.id" :value="kb.id">
              {{ kb.name }}
            </option>
          </select>
        </div>

        <div v-if="!selectedKBId" class="no-kb-hint">
          请先在左侧选择一个知识库
        </div>

        <div class="chat-settings" v-if="selectedKBId">
          <label class="setting-item">
            <span class="setting-label">检索数量</span>
            <select v-model="topK" class="setting-select">
              <option :value="3">3</option>
              <option :value="5">5</option>
              <option :value="10">10</option>
            </select>
          </label>
        </div>
      </div>

      <div class="chat-main">
        <div class="messages-container" ref="messagesContainer">
          <div v-if="messages.length === 0" class="empty-chat">
            <div class="empty-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
                <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2v10z"/>
              </svg>
            </div>
            <h3>开始对话</h3>
            <p v-if="selectedKBId">输入您的问题，知识库将基于已索引的文档为您生成回答</p>
            <p v-else>请先选择一个知识库开始对话</p>
          </div>

          <div
            v-for="(msg, index) in messages"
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

          <div v-if="streaming" class="message assistant streaming">
            <div class="message-avatar">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                <polygon points="12,2 15.09,8.26 22,9.27 17,14.14 18.18,21.02 12,17.77 5.82,21.02 7,14.14 2,9.27 8.91,8.26"/>
              </svg>
            </div>
            <div class="message-content">
              <div class="message-text" v-html="renderMarkdown(streamContent)"></div>
              <div class="streaming-indicator">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        </div>

        <div class="chat-input-container">
          <div class="chat-input-wrapper">
            <textarea
              v-model="inputMessage"
              class="chat-input"
              placeholder="输入您的问题..."
              rows="1"
              :disabled="!selectedKBId || streaming"
              @keydown.enter.exact.prevent="sendMessage"
              @input="autoResize"
            ></textarea>
            <button
              class="send-btn"
              :disabled="!inputMessage.trim() || streaming || !selectedKBId"
              @click="sendMessage"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="22" y1="2" x2="11" y2="13"/>
                <polygon points="22,2 15,22 11,13 2,9"/>
              </svg>
            </button>
          </div>
          <div class="input-hint">
            按 Enter 发送，Shift + Enter 换行
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { marked } from 'marked'
import { useKnowledgeBaseStore } from '@/stores/knowledgeBase'

interface Message {
  role: 'user' | 'assistant'
  content: string
  references?: Reference[]
}

interface Reference {
  chunkId: number
  documentName: string
  content: string
  score: number
}

const route = useRoute()
const kbStore = useKnowledgeBaseStore()

const selectedKBId = ref<string | null>(null)
const inputMessage = ref('')
const messages = ref<Message[]>([])
const streaming = ref(false)
const streamContent = ref('')
const topK = ref(5)
const messagesContainer = ref<HTMLElement | null>(null)

function onKBChange() {
  const kb = kbStore.knowledgeBases.find(k => k.id === selectedKBId.value)
  if (kb) {
    kbStore.setCurrentKB(kb)
  }
}

function renderMarkdown(text: string): string {
  return marked(text) as string
}

function autoResize(e: Event) {
  const textarea = e.target as HTMLTextAreaElement
  textarea.style.height = 'auto'
  textarea.style.height = Math.min(textarea.scrollHeight, 150) + 'px'
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

async function sendMessage() {
  const content = inputMessage.value.trim()
  if (!content || !selectedKBId.value || streaming.value) return

  messages.value.push({ role: 'user', content })
  inputMessage.value = ''
  streaming.value = true
  streamContent.value = ''
  scrollToBottom()

  let fullContent = ''
  let currentReferences: Reference[] = []
  let pendingDelta = ''
  let flushTimeout: ReturnType<typeof setTimeout> | null = null

  function flushDelta() {
    if (pendingDelta) {
      fullContent += pendingDelta
      streamContent.value = fullContent
      scrollToBottom()
      pendingDelta = ''
    }
  }

  try {
    const token = localStorage.getItem('token')
    const response = await fetch(`/api/kbs/${selectedKBId.value}/chat/ask/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': token || ''
      },
      body: JSON.stringify({
        question: content,
        topK: topK.value
      })
    })

    const reader = response.body?.getReader()
    const decoder = new TextDecoder()

    if (reader) {
      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        const chunk = decoder.decode(value)
        const lines = chunk.split('\n')

        for (const line of lines) {
          if (line.startsWith('event:')) continue

          if (line.startsWith('data:')) {
            const data = line.slice(5).trim()
            if (!data || data === '[DONE]') continue

            try {
              const parsed = JSON.parse(data)

              if (parsed.userMessageId && !parsed.answer) {
                // metadata - ignore
              } else if (Array.isArray(parsed)) {
                currentReferences = parsed
              } else if (parsed.content !== undefined) {
                pendingDelta += parsed.content
                if (!flushTimeout) {
                  flushTimeout = setTimeout(() => {
                    flushDelta()
                    flushTimeout = null
                  }, 50)
                }
              } else if (parsed.answer !== undefined) {
                if (flushTimeout) {
                  clearTimeout(flushTimeout)
                  flushTimeout = null
                }
                flushDelta()
                messages.value.push({
                  role: 'assistant',
                  content: fullContent || parsed.answer,
                  references: currentReferences
                })
              } else if (parsed.code || parsed.message) {
                fullContent += `\n\n[错误] ${parsed.message || parsed.code}`
              }
            } catch {
              // Ignore parse errors
            }
          }
        }
      }
    }
  } catch (error) {
    console.error('Chat error:', error)
    if (pendingDelta) {
      fullContent += pendingDelta
    }
    if (fullContent) {
      messages.value.push({
        role: 'assistant',
        content: fullContent || '抱歉，发生了错误。请稍后重试。',
        references: currentReferences
      })
    } else {
      messages.value.push({
        role: 'assistant',
        content: '抱歉，发生了错误。请稍后重试。'
      })
    }
  } finally {
    if (flushTimeout) {
      clearTimeout(flushTimeout)
    }
    flushDelta()
    streaming.value = false
    streamContent.value = ''
    scrollToBottom()
  }
}

onMounted(async () => {
  await kbStore.fetchKnowledgeBases()

  if (route.params.kbId) {
    selectedKBId.value = String(route.params.kbId)
    onKBChange()
  } else if (kbStore.currentKB) {
    selectedKBId.value = kbStore.currentKB.id
  } else if (kbStore.knowledgeBases.length > 0) {
    selectedKBId.value = kbStore.knowledgeBases[0].id
    onKBChange()
  }
})
</script>

<style scoped>
.chat-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.chat-sidebar {
  width: 260px;
  background: var(--color-bg-surface);
  border-right: 1px solid var(--color-border);
  padding: var(--space-5);
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  margin-bottom: var(--space-6);
}

.sidebar-title {
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--color-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: var(--space-3);
}

.kb-select {
  width: 100%;
  padding: var(--space-3);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: var(--text-sm);
  color: var(--color-text-primary);
  background: var(--color-bg-surface);
  cursor: pointer;
}

.no-kb-hint {
  text-align: center;
  color: var(--color-text-tertiary);
  font-size: var(--text-sm);
  padding: var(--space-4);
}

.chat-settings {
  margin-top: auto;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.setting-label {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
}

.setting-select {
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  font-size: var(--text-sm);
  background: var(--color-bg-surface);
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-6);
}

.empty-chat {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  color: var(--color-text-secondary);
}

.empty-icon {
  width: 64px;
  height: 64px;
  margin-bottom: var(--space-4);
  color: var(--color-text-tertiary);
}

.empty-icon svg {
  width: 100%;
  height: 100%;
}

.empty-chat h3 {
  font-size: var(--text-lg);
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: var(--space-2);
}

.empty-chat p {
  font-size: var(--text-sm);
  max-width: 300px;
}

.message {
  display: flex;
  gap: var(--space-4);
  margin-bottom: var(--space-6);
  animation: messageIn 0.3s ease-out;
}

@keyframes messageIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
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
  max-width: 70%;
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
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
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

.streaming-indicator {
  display: flex;
  gap: 4px;
  padding: var(--space-2);
}

.streaming-indicator span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-accent);
  animation: bounce 1.4s infinite ease-in-out;
}

.streaming-indicator span:nth-child(1) { animation-delay: 0s; }
.streaming-indicator span:nth-child(2) { animation-delay: 0.2s; }
.streaming-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

.chat-input-container {
  padding: var(--space-4) var(--space-6);
  background: var(--color-bg-surface);
  border-top: 1px solid var(--color-border);
}

.chat-input-wrapper {
  display: flex;
  gap: var(--space-3);
  align-items: flex-end;
}

.chat-input {
  flex: 1;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  font-size: var(--text-base);
  color: var(--color-text-primary);
  background: var(--color-bg-page);
  resize: none;
  max-height: 150px;
  line-height: var(--leading-normal);
}

.chat-input:focus {
  border-color: var(--color-accent);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.chat-input:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.send-btn {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-md);
  background: var(--color-primary);
  color: var(--color-text-inverse);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all var(--transition-fast);
  flex-shrink: 0;
}

.send-btn:hover:not(:disabled) {
  background: var(--color-primary-dark);
  transform: translateY(-1px);
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.send-btn svg {
  width: 20px;
  height: 20px;
}

.input-hint {
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
  margin-top: var(--space-2);
  text-align: center;
}
</style>
