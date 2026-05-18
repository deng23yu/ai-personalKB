<template>
  <div class="documents-page">
    <header class="page-header">
      <div class="header-content">
        <router-link to="/" class="back-link">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="15,18 9,12 15,6"/>
          </svg>
        </router-link>
        <div>
          <h1 class="page-title">文档管理</h1>
          <p class="page-subtitle">{{ kbStore.currentKB?.name }}</p>
        </div>
      </div>
      <div class="header-actions">
        <label class="upload-btn">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4"/>
            <polyline points="17,8 12,3 7,8"/>
            <line x1="12" y1="3" x2="12" y2="15"/>
          </svg>
          {{ docStore.uploading ? '上传中...' : '上传文档' }}
          <input
            type="file"
            accept=".txt,.pdf,.md"
            class="sr-only"
            @change="handleUpload"
            :disabled="docStore.uploading"
          />
        </label>
      </div>
    </header>

    <div class="documents-content">
      <div v-if="kbNotFound" class="error-state">
        <div class="error-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
            <circle cx="12" cy="12" r="10"/>
            <line x1="12" y1="8" x2="12" y2="12"/>
            <line x1="12" y1="16" x2="12.01" y2="16"/>
          </svg>
        </div>
        <h3>知识库不存在</h3>
        <p>该知识库可能已被删除或您没有访问权限</p>
        <router-link to="/" class="back-home-btn">返回首页</router-link>
      </div>

      <div v-else-if="docStore.loading" class="loading-state">
        <div class="loading-spinner"></div>
        <span>加载中...</span>
      </div>

      <div v-else-if="docStore.documents.length === 0" class="empty-state">
        <div class="empty-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
            <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
            <polyline points="14,2 14,8 20,8"/>
          </svg>
        </div>
        <h3>暂无文档</h3>
        <p>上传您的第一个文档开始构建知识库</p>
      </div>

      <div v-else class="documents-grid">
        <div
          v-for="doc in docStore.documents"
          :key="doc.id"
          class="document-card"
        >
          <div class="doc-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
              <polyline points="14,2 14,8 20,8"/>
            </svg>
          </div>
          <div class="doc-info">
            <h3 class="doc-name">{{ doc.filename }}</h3>
            <div class="doc-meta">
              <span class="doc-size">{{ formatFileSize(doc.fileSize) }}</span>
              <span class="doc-sep">·</span>
              <span class="doc-chunks">{{ doc.chunkCount }} 切片</span>
            </div>
            <div class="doc-status" :class="doc.status.toLowerCase()">
              {{ statusText[doc.status] || doc.status }}
            </div>
          </div>
          <div class="doc-actions">
            <button
              v-if="doc.status === 'FAILED'"
              class="action-btn retry"
              @click="retryDoc(doc.id)"
              title="重试"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="23,4 23,10 17,10"/>
                <path d="M20.49 15a9 9 0 11-2.12-9.36L23 10"/>
              </svg>
            </button>
            <button
              class="action-btn delete"
              @click="deleteDoc(doc.id)"
              title="删除"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="3,6 5,6 21,6"/>
                <path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useKnowledgeBaseStore } from '@/stores/knowledgeBase'
import { useDocumentStore } from '@/stores/documents'
import { formatFileSize } from '@/utils/format'

const route = useRoute()
const kbStore = useKnowledgeBaseStore()
const docStore = useDocumentStore()
const kbNotFound = ref(false)

const statusText: Record<string, string> = {
  UPLOADING: '上传中',
  UPLOADED: '已上传',
  PROCESSING: '处理中',
  INDEXED: '已索引',
  FAILED: '失败'
}

const kbId = computed(() => String(route.params.kbId))

async function handleUpload(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  await docStore.uploadDocument(kbId.value, file)
  input.value = ''
}

async function retryDoc(docId: string) {
  await docStore.retryDocument(kbId.value, docId)
}

async function deleteDoc(docId: string) {
  if (!confirm('确定要删除这个文档吗？')) return
  await docStore.deleteDocument(kbId.value, docId)
}

onMounted(async () => {
  kbNotFound.value = false
  if (kbStore.knowledgeBases.length === 0) {
    await kbStore.fetchKnowledgeBases()
  }
  const kb = kbStore.knowledgeBases.find(k => k.id === kbId.value)
  if (kb) {
    kbStore.setCurrentKB(kb)
    await docStore.fetchDocuments(kbId.value)
  } else {
    kbNotFound.value = true
  }
})
</script>

<style scoped>
.documents-page {
  padding: var(--space-6);
  max-width: 1000px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-6);
}

.header-content {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.back-link {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  transition: all var(--transition-fast);
}

.back-link:hover {
  background: var(--color-bg-hover);
  color: var(--color-text-primary);
}

.back-link svg {
  width: 20px;
  height: 20px;
}

.page-title {
  font-size: var(--text-2xl);
  font-weight: 700;
  letter-spacing: -0.02em;
}

.page-subtitle {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.upload-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-5);
  background: var(--color-primary);
  color: var(--color-text-inverse);
  font-weight: 500;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.upload-btn:hover {
  background: var(--color-primary-dark);
}

.upload-btn svg {
  width: 18px;
  height: 18px;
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

.error-state {
  text-align: center;
  padding: var(--space-16);
  background: var(--color-bg-surface);
  border: 1px dashed var(--color-border);
  border-radius: var(--radius-lg);
}

.error-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto var(--space-4);
  color: var(--color-error);
}

.error-icon svg {
  width: 100%;
  height: 100%;
}

.error-state h3 {
  font-size: var(--text-lg);
  font-weight: 600;
  margin-bottom: var(--space-2);
}

.error-state p {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
  margin-bottom: var(--space-4);
}

.back-home-btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-5);
  background: var(--color-primary);
  color: var(--color-text-inverse);
  font-weight: 500;
  border-radius: var(--radius-md);
  text-decoration: none;
  transition: all var(--transition-fast);
}

.back-home-btn:hover {
  background: var(--color-primary-dark);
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

.documents-grid {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.document-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-4);
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  transition: all var(--transition-fast);
}

.document-card:hover {
  border-color: var(--color-primary-light);
  box-shadow: var(--shadow-sm);
}

.doc-icon {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-md);
  background: var(--color-bg-hover);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-primary);
  flex-shrink: 0;
}

.doc-icon svg {
  width: 24px;
  height: 24px;
}

.doc-info {
  flex: 1;
  min-width: 0;
}

.doc-name {
  font-size: var(--text-base);
  font-weight: 500;
  margin-bottom: var(--space-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-meta {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
  margin-bottom: var(--space-2);
}

.doc-sep {
  color: var(--color-border);
}

.doc-status {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-sm);
  font-size: var(--text-xs);
  font-weight: 500;
}

.doc-status.uploaded,
.doc-status.uploading {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-accent);
}

.doc-status.processing {
  background: rgba(217, 119, 6, 0.1);
  color: var(--color-warning);
}

.doc-status.indexed {
  background: rgba(5, 150, 105, 0.1);
  color: var(--color-success);
}

.doc-status.failed {
  background: rgba(220, 38, 38, 0.1);
  color: var(--color-error);
}

.doc-actions {
  display: flex;
  gap: var(--space-2);
}

.action-btn {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
  transition: all var(--transition-fast);
}

.action-btn:hover {
  background: var(--color-bg-hover);
}

.action-btn.retry:hover {
  color: var(--color-warning);
}

.action-btn.delete:hover {
  color: var(--color-error);
}

.action-btn svg {
  width: 18px;
  height: 18px;
}
</style>
