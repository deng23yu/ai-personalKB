<template>
  <div class="dashboard-page">
    <header class="page-header">
      <div class="header-content">
        <h1 class="page-title">工作台</h1>
        <p class="page-subtitle">管理和组织您的知识库</p>
      </div>
      <button class="create-btn" @click="showCreateModal = true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="5" x2="12" y2="19"/>
          <line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        新建知识库
      </button>
    </header>

    <div class="kb-grid">
      <div
        v-for="kb in kbStore.knowledgeBases"
        :key="kb.id"
        class="kb-card"
        :class="{ active: kbStore.currentKB?.id === kb.id }"
        @click="selectKB(kb)"
      >
        <div class="kb-card-header">
          <div class="kb-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M4 19.5A2.5 2.5 0 016.5 17H20"/>
              <path d="M6.5 2H20v20H6.5A2.5 2.5 0 014 19.5v-15A2.5 2.5 0 016.5 2z"/>
            </svg>
          </div>
          <div class="kb-actions">
            <button class="action-btn" @click.stop="deleteKB(kb.id)" title="删除">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="3,6 5,6 21,6"/>
                <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
              </svg>
            </button>
          </div>
        </div>
        <h3 class="kb-name">{{ kb.name }}</h3>
        <p class="kb-description">{{ kb.description || '暂无描述' }}</p>
        <div class="kb-meta">
          <span class="kb-docs">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
              <polyline points="14,2 14,8 20,8"/>
            </svg>
            {{ kb.documentCount || 0 }} 文档
          </span>
          <span class="kb-date">{{ formatDate(kb.updatedAt) }}</span>
        </div>
      </div>

      <div v-if="kbStore.knowledgeBases.length === 0 && !kbStore.loading" class="empty-state">
        <div class="empty-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
            <path d="M4 19.5A2.5 2.5 0 016.5 17H20"/>
            <path d="M6.5 2H20v20H6.5A2.5 2.5 0 014 19.5v-15A2.5 2.5 0 016.5 2z"/>
          </svg>
        </div>
        <h3 class="empty-title">暂无知识库</h3>
        <p class="empty-text">点击上方按钮创建您的第一个知识库</p>
      </div>

      <div v-if="kbStore.loading" class="loading-state">
        <div class="loading-spinner"></div>
        <span>加载中...</span>
      </div>
    </div>

    <div v-if="kbStore.currentKB" class="quick-actions">
      <h2 class="section-title">快捷操作</h2>
      <div class="action-cards">
        <router-link :to="`/chat/${kbStore.currentKB.id}`" class="action-card">
          <div class="action-icon chat">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2v10z"/>
            </svg>
          </div>
          <div class="action-content">
            <h3>智能问答</h3>
            <p>向知识库提问，获取 AI 回答</p>
          </div>
          <svg class="action-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="9,18 15,12 9,6"/>
          </svg>
        </router-link>

        <router-link :to="`/documents/${kbStore.currentKB.id}`" class="action-card">
          <div class="action-icon docs">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
              <polyline points="14,2 14,8 20,8"/>
              <line x1="12" y1="18" x2="12" y2="12"/>
              <line x1="9" y1="15" x2="15" y2="15"/>
            </svg>
          </div>
          <div class="action-content">
            <h3>文档管理</h3>
            <p>上传和管理知识库文档</p>
          </div>
          <svg class="action-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="9,18 15,12 9,6"/>
          </svg>
        </router-link>

        <router-link to="/history" class="action-card">
          <div class="action-icon history">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <circle cx="12" cy="12" r="10"/>
              <polyline points="12,6 12,12 16,14"/>
            </svg>
          </div>
          <div class="action-content">
            <h3>历史记录</h3>
            <p>查看问答历史和会话</p>
          </div>
          <svg class="action-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="9,18 15,12 9,6"/>
          </svg>
        </router-link>
      </div>
    </div>

    <Teleport to="body">
      <div v-if="showCreateModal" class="modal-overlay" @click.self="showCreateModal = false">
        <div class="modal">
          <div class="modal-header">
            <h2>新建知识库</h2>
            <button class="modal-close" @click="showCreateModal = false">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <line x1="18" y1="6" x2="6" y2="18"/>
                <line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>
          <form class="modal-form" @submit.prevent="createKB">
            <div class="form-group">
              <label for="kbName" class="form-label">名称</label>
              <input
                id="kbName"
                v-model="newKB.name"
                type="text"
                class="form-input"
                placeholder="给知识库起个名字"
                required
              />
            </div>
            <div class="form-group">
              <label for="kbDesc" class="form-label">描述</label>
              <textarea
                id="kbDesc"
                v-model="newKB.description"
                class="form-textarea"
                placeholder="简要描述知识库的用途（可选）"
                rows="3"
              ></textarea>
            </div>
            <div class="modal-actions">
              <button type="button" class="btn-secondary" @click="showCreateModal = false">
                取消
              </button>
              <button type="submit" class="btn-primary" :disabled="creating">
                {{ creating ? '创建中...' : '创建' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useKnowledgeBaseStore, type KnowledgeBase } from '@/stores/knowledgeBase'
import { formatDate } from '@/utils/format'

const kbStore = useKnowledgeBaseStore()

const showCreateModal = ref(false)
const creating = ref(false)
const newKB = reactive({
  name: '',
  description: ''
})

function selectKB(kb: KnowledgeBase) {
  kbStore.setCurrentKB(kb)
}

async function createKB() {
  if (!newKB.name.trim()) return

  creating.value = true
  try {
    await kbStore.createKnowledgeBase({
      name: newKB.name,
      description: newKB.description
    })
    showCreateModal.value = false
    newKB.name = ''
    newKB.description = ''
  } finally {
    creating.value = false
  }
}

async function deleteKB(id: string) {
  if (!confirm('确定要删除这个知识库吗？')) return
  await kbStore.deleteKnowledgeBase(id)
}

onMounted(async () => {
  await kbStore.fetchKnowledgeBases()
  if (kbStore.knowledgeBases.length > 0 && !kbStore.currentKB) {
    kbStore.setCurrentKB(kbStore.knowledgeBases[0])
  }
})
</script>

<style scoped>
.dashboard-page {
  padding: var(--space-8);
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-8);
}

.page-title {
  font-size: var(--text-3xl);
  font-weight: 700;
  letter-spacing: -0.02em;
  margin-bottom: var(--space-2);
}

.page-subtitle {
  color: var(--color-text-secondary);
}

.create-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-5);
  background: var(--color-primary);
  color: var(--color-text-inverse);
  font-weight: 500;
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.create-btn:hover {
  background: var(--color-primary-dark);
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.create-btn svg {
  width: 18px;
  height: 18px;
}

.kb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-10);
}

.loading-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: var(--space-8);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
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

.kb-card {
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.kb-card:hover {
  border-color: var(--color-primary-light);
  box-shadow: var(--shadow-md);
}

.kb-card.active {
  border-color: var(--color-accent);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.kb-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-4);
}

.kb-icon {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-md);
  background: var(--color-bg-hover);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-primary);
}

.kb-icon svg {
  width: 24px;
  height: 24px;
}

.kb-actions {
  display: flex;
  gap: var(--space-2);
}

.action-btn {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
  transition: all var(--transition-fast);
}

.action-btn:hover {
  background: var(--color-bg-hover);
  color: var(--color-error);
}

.action-btn svg {
  width: 16px;
  height: 16px;
}

.kb-name {
  font-size: var(--text-lg);
  font-weight: 600;
  margin-bottom: var(--space-2);
}

.kb-description {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
  margin-bottom: var(--space-4);
  line-height: var(--leading-relaxed);
}

.kb-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.kb-docs {
  display: flex;
  align-items: center;
  gap: var(--space-1);
}

.kb-docs svg {
  width: 14px;
  height: 14px;
}

.empty-state {
  grid-column: 1 / -1;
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

.empty-title {
  font-size: var(--text-lg);
  font-weight: 600;
  margin-bottom: var(--space-2);
}

.empty-text {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.section-title {
  font-size: var(--text-xl);
  font-weight: 600;
  margin-bottom: var(--space-5);
}

.action-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-4);
}

.action-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  text-decoration: none;
  transition: all var(--transition-fast);
}

.action-card:hover {
  border-color: var(--color-primary-light);
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.action-icon {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.action-icon.chat {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-accent);
}

.action-icon.docs {
  background: rgba(5, 150, 105, 0.1);
  color: var(--color-success);
}

.action-icon.history {
  background: rgba(217, 119, 6, 0.1);
  color: var(--color-warning);
}

.action-icon svg {
  width: 24px;
  height: 24px;
}

.action-content {
  flex: 1;
}

.action-content h3 {
  font-size: var(--text-base);
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: var(--space-1);
}

.action-content p {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
}

.action-arrow {
  width: 20px;
  height: 20px;
  color: var(--color-text-tertiary);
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
  max-width: 480px;
  background: var(--color-bg-surface);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-xl);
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

.modal-form {
  padding: var(--space-6);
}

.form-group {
  margin-bottom: var(--space-5);
}

.form-label {
  display: block;
  font-size: var(--text-sm);
  font-weight: 500;
  margin-bottom: var(--space-2);
}

.form-input,
.form-textarea {
  width: 100%;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: var(--text-base);
  color: var(--color-text-primary);
  background: var(--color-bg-surface);
  transition: all var(--transition-fast);
}

.form-input:focus,
.form-textarea:focus {
  border-color: var(--color-accent);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.form-textarea {
  resize: vertical;
  min-height: 80px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  padding-top: var(--space-4);
}

.btn-secondary,
.btn-primary {
  padding: var(--space-3) var(--space-5);
  font-weight: 500;
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.btn-secondary {
  background: var(--color-bg-hover);
  color: var(--color-text-primary);
}

.btn-secondary:hover {
  background: var(--color-bg-active);
}

.btn-primary {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.btn-primary:hover:not(:disabled) {
  background: var(--color-primary-dark);
}

.btn-primary:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}
</style>
