# Phase 13 前端聊天页面、SSE 流式渲染与引用来源展示文档 v1.0

## 1. 目标

Phase 13 的目标是在当前后端能力之上补齐一个可直接使用的前端聊天工作台：

- 登录 / 注册。
- 知识库列表与创建。
- 基于选中知识库发起 SSE 流式问答。
- 实时拼接 `delta` 内容。
- 展示引用来源。
- 展示流事件数、延迟、缓存命中、Token 用量。
- 保持与后端同源访问，避免本地 CORS 复杂度。

## 2. 设计方向

本页面使用 `frontend-design` 与 `ui-ux-pro-max` 两个 skill 共同约束：

- 产品类型：AI 个人知识库 SaaS / 数据密集型工作台。
- 视觉方向：工业感、纸面质感、命令台式知识工作流。
- UX 原则：首屏就是可用工作台，不做营销落地页。
- 交互重点：稳定的三栏布局、清晰的登录态、知识库选择、SSE 流式反馈和引用来源检查。

页面避免大面积装饰型 hero，也避免单一紫蓝渐变风格。整体偏“研究员桌面 + SaaS 控制台”，以高对比边框、纸色背景和稳定信息密度为主。

## 3. 文件位置

前端静态文件直接放在 Spring Boot 静态资源目录：

- `backend/src/main/resources/static/app/index.html`
- `backend/src/main/resources/static/app/styles.css`
- `backend/src/main/resources/static/app/app.js`

访问地址：

```text
http://127.0.0.1:18080/app/index.html
```

因为页面与后端 API 同源，所以默认 API Base 为：

```text
/api
```

## 4. 页面结构

```text
左侧：账户 / 当前用户 / 知识库列表
中间：聊天消息流 / 输入框 / TopK / 发送
右侧：引用来源 / 流状态指标
```

核心交互：

1. 用户注册或登录。
2. 页面保存 Token 到 localStorage。
3. 自动读取当前用户和知识库列表。
4. 用户创建或选择知识库。
5. 输入问题并通过 SSE 发送。
6. 页面解析 `metadata`、`references`、`delta`、`done`、`error`。
7. 实时渲染 AI 回复。
8. 在右侧展示引用来源和流状态。

## 5. SSE 解析

前端使用 `fetch + ReadableStream`，而不是浏览器原生 `EventSource`。

原因：

- `EventSource` 只适合 GET。
- 当前后端流式问答是 POST JSON Body。
- `fetch` 能直接携带 Token Header 和请求体。

解析方式：

```text
ReadableStream chunk
 -> TextDecoder
 -> 按空行切分 SSE block
 -> 读取 event / data
 -> JSON.parse(data)
 -> 调用对应 handler
```

## 6. 当前限制

- 当前前端是无构建静态页面，没有 React/Vue 状态管理。
- 当前不包含文档上传 UI。
- 当前不包含历史会话列表 UI。
- 当前不支持停止生成。
- 当前引用来源展示为基础卡片，后续可扩展 chunk preview 和文档跳转。

## 7. 后续增强建议

- 增加文档上传和文档状态页。
- 增加会话列表和历史消息恢复。
- 增加停止生成接口与前端中断控制。
- 增加 Markdown 渲染和代码块高亮。
- 增加引用来源 chunk preview。
- 增加管理后台轻量 UI。
