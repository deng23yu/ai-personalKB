<template>
  <div class="admin-page">
    <header class="page-header">
      <h1 class="page-title">管理后台</h1>
      <p class="page-subtitle">系统管理与数据监控</p>
    </header>

    <div class="admin-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.id"
        class="tab-btn"
        :class="{ active: activeTab === tab.id }"
        @click="switchTab(tab.id)"
      >
        {{ tab.label }}
      </button>
    </div>

    <div class="tab-content">
      <div v-if="activeTab === 'users'" class="panel">
        <div class="panel-header">
          <h2>用户管理</h2>
        </div>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>用户名</th>
                <th>邮箱</th>
                <th>角色</th>
                <th>状态</th>
                <th>注册时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="user in adminStore.users" :key="user.id">
                <td>{{ user.id }}</td>
                <td>{{ user.username }}</td>
                <td>{{ user.email || '-' }}</td>
                <td>
                  <span class="badge" :class="user.role.toLowerCase()">
                    {{ user.role === 'ADMIN' ? '管理员' : '用户' }}
                  </span>
                </td>
                <td>
                  <span class="badge" :class="user.status.toLowerCase()">
                    {{ user.status === 'NORMAL' ? '正常' : '禁用' }}
                  </span>
                </td>
                <td>{{ formatDate(user.createdAt) }}</td>
                <td>
                  <button
                    v-if="user.role !== 'ADMIN'"
                    class="table-action"
                    @click="toggleUserStatus(user)"
                  >
                    {{ user.status === 'NORMAL' ? '禁用' : '启用' }}
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div v-if="activeTab === 'documents'" class="panel">
        <div class="panel-header">
          <h2>文档管理</h2>
        </div>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>文档名</th>
                <th>知识库</th>
                <th>状态</th>
                <th>大小</th>
                <th>切片</th>
                <th>创建时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="doc in adminStore.documents" :key="doc.id">
                <td>{{ doc.id }}</td>
                <td>{{ doc.name }}</td>
                <td>{{ doc.kbName }}</td>
                <td>
                  <span class="badge" :class="doc.status.toLowerCase()">
                    {{ statusText[doc.status] || doc.status }}
                  </span>
                </td>
                <td>{{ formatFileSize(doc.size) }}</td>
                <td>{{ doc.chunkCount }}</td>
                <td>{{ formatDate(doc.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div v-if="activeTab === 'usage'" class="panel">
        <div class="panel-header">
          <h2>用量统计</h2>
        </div>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>日期</th>
                <th>用户</th>
                <th>AI 调用次数</th>
                <th>Token 用量</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="usage in adminStore.usages" :key="`${usage.date}-${usage.userId}`">
                <td>{{ usage.date }}</td>
                <td>{{ usage.username }}</td>
                <td>{{ usage.callCount }}</td>
                <td>{{ usage.tokenCount }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div v-if="activeTab === 'aiLogs'" class="panel">
        <div class="panel-header">
          <h2>AI 调用日志</h2>
        </div>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>用户</th>
                <th>问题</th>
                <th>答案</th>
                <th>Token</th>
                <th>延迟</th>
                <th>调用时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="log in adminStore.aiLogs" :key="log.id">
                <td>{{ log.id }}</td>
                <td>{{ log.username }}</td>
                <td class="truncate">{{ log.question }}</td>
                <td class="truncate">{{ log.answer }}</td>
                <td>{{ log.tokensUsed }}</td>
                <td>{{ log.latencyMs }}ms</td>
                <td>{{ formatDateTime(log.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useAdminStore, type AdminUser } from '@/stores/admin'
import { formatDate, formatDateTime, formatFileSize } from '@/utils/format'

const adminStore = useAdminStore()

const tabs = [
  { id: 'users', label: '用户管理' },
  { id: 'documents', label: '文档管理' },
  { id: 'usage', label: '用量统计' },
  { id: 'aiLogs', label: 'AI 日志' }
]

const activeTab = ref('users')

const statusText: Record<string, string> = {
  UPLOADING: '上传中',
  UPLOADED: '已上传',
  PROCESSING: '处理中',
  INDEXED: '已索引',
  FAILED: '失败'
}

async function switchTab(tab: string) {
  activeTab.value = tab
  if (tab === 'users') await adminStore.fetchUsers()
  else if (tab === 'documents') await adminStore.fetchDocuments()
  else if (tab === 'usage') await adminStore.fetchUsages()
  else if (tab === 'aiLogs') await adminStore.fetchAiLogs()
}

async function toggleUserStatus(user: AdminUser) {
  const newStatus = user.status === 'NORMAL' ? 'DISABLED' : 'NORMAL'
  await adminStore.updateUserStatus(user.id, newStatus)
}

onMounted(() => {
  adminStore.fetchUsers()
})
</script>

<style scoped>
.admin-page {
  padding: var(--space-6);
  max-width: 1200px;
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

.admin-tabs {
  display: flex;
  gap: var(--space-2);
  margin-bottom: var(--space-6);
  border-bottom: 1px solid var(--color-border);
  padding-bottom: var(--space-4);
}

.tab-btn {
  padding: var(--space-3) var(--space-5);
  font-weight: 500;
  color: var(--color-text-secondary);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.tab-btn:hover {
  background: var(--color-bg-hover);
  color: var(--color-text-primary);
}

.tab-btn.active {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.panel {
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.panel-header {
  padding: var(--space-5);
  border-bottom: 1px solid var(--color-border-light);
}

.panel-header h2 {
  font-size: var(--text-lg);
  font-weight: 600;
}

.table-container {
  overflow-x: auto;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table th,
.data-table td {
  padding: var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--color-border-light);
}

.data-table th {
  font-size: var(--text-xs);
  font-weight: 600;
  color: var(--color-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  background: var(--color-bg-hover);
}

.data-table td {
  font-size: var(--text-sm);
}

.data-table tbody tr:hover {
  background: var(--color-bg-hover);
}

.badge {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-sm);
  font-size: var(--text-xs);
  font-weight: 500;
}

.badge.admin {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-accent);
}

.badge.user {
  background: var(--color-bg-hover);
  color: var(--color-text-secondary);
}

.badge.normal {
  background: rgba(5, 150, 105, 0.1);
  color: var(--color-success);
}

.badge.disabled {
  background: rgba(220, 38, 38, 0.1);
  color: var(--color-error);
}

.badge.indexed {
  background: rgba(5, 150, 105, 0.1);
  color: var(--color-success);
}

.badge.processing {
  background: rgba(217, 119, 6, 0.1);
  color: var(--color-warning);
}

.badge.failed {
  background: rgba(220, 38, 38, 0.1);
  color: var(--color-error);
}

.badge.uploading {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-accent);
}

.badge.uploaded {
  background: rgba(37, 99, 235, 0.1);
  color: var(--color-accent);
}

.table-action {
  padding: var(--space-2) var(--space-3);
  font-size: var(--text-xs);
  font-weight: 500;
  color: var(--color-accent);
  background: rgba(37, 99, 235, 0.1);
  border-radius: var(--radius-sm);
  transition: all var(--transition-fast);
}

.table-action:hover {
  background: rgba(37, 99, 235, 0.2);
}

.truncate {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
