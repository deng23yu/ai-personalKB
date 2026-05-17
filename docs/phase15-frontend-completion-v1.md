# Phase 15：前端功能补齐文档 v1.0

## 1. 目标

在 Phase 14 的 Vue 3 工程基础上，补齐后端核心 API 对应的前端页面，让系统从“聊天工作台”升级为“知识库 SaaS 工作台”。

本阶段仍保持简洁、高级、工作台式设计，不做普通后台模板化页面。

## 2. 技术栈

- Vue 3
- Vite
- TypeScript
- Pinia
- Vue Router

## 3. 已补齐页面

### 3.1 文档处理台

对应接口：

- `POST /api/kbs/{kbId}/documents`
- `GET /api/kbs/{kbId}/documents`
- `DELETE /api/kbs/{kbId}/documents/{documentId}`
- `POST /api/kbs/{kbId}/documents/{documentId}/retry`

页面能力：

- 上传 PDF / TXT / Markdown
- 查看文档列表
- 查看文档状态
- 查看文件大小、切片数量、更新时间
- 失败或需要重跑时手动重试
- 删除文档

### 3.2 历史会话

对应接口：

- `GET /api/chats`
- `GET /api/chats/{sessionId}/messages`
- `DELETE /api/chats/{sessionId}`

页面能力：

- 查看当前知识库下的历史会话
- 查看会话消息
- 删除会话
- 将历史会话恢复到问答区继续提问

### 3.3 管理后台

对应接口：

- `GET /api/admin/users`
- `PUT /api/admin/users/{userId}/status`
- `GET /api/admin/documents`
- `GET /api/admin/doc-tasks`
- `GET /api/admin/ai-logs`
- `GET /api/admin/usages`
- `GET /api/admin/search-index`
- `POST /api/admin/search-index/rebuild`
- `POST /api/admin/documents/{documentId}/retry`

页面能力：

- 管理员查看用户列表
- 启用 / 禁用用户
- 查看全站文档状态
- 管理端重试文档
- 查看文档处理任务
- 查看 AI 调用日志
- 查看每日用量统计
- 查看搜索索引状态
- 提交索引重建任务

普通用户访问管理后台时会展示权限提示。

## 4. 页面结构

前端采用统一工作台布局：

```text
左侧：账户 / API / 视图导航 / 知识库
中间：Chat / Documents / History / Admin 工作区
右侧：引用来源 / 流式指标
```

视图导航包括：

- 问答
- 文档
- 历史
- 管理

## 5. 新增前端文件

- `frontend/src/stores/ui.ts`
- `frontend/src/stores/documents.ts`
- `frontend/src/stores/history.ts`
- `frontend/src/stores/admin.ts`
- `frontend/src/components/DocumentsPanel.vue`
- `frontend/src/components/HistoryPanel.vue`
- `frontend/src/components/AdminPanel.vue`
- `frontend/src/utils/format.ts`

## 6. 验证结果

已通过：

```powershell
cd D:\codex\ai-exercise\frontend
npm run build
```

构建产物输出到：

```text
backend/src/main/resources/static/vue-app
```
