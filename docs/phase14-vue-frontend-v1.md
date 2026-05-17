# Phase 14：Vue 3 前端工程升级

## 目标

将原 Spring Boot 静态 HTML 页面升级为独立前端工程：

- Vue 3
- Vite
- TypeScript
- Pinia
- Vue Router

## 页面结构

第一版仍保持 AI 个人知识库工作台，不做营销首页：

- 左侧：登录/注册、API 配置、知识库列表与创建
- 中间：当前知识库、SSE 流式聊天、问题输入
- 右侧：引用来源、流式指标、缓存和 Token 指标

## 工程目录

```text
frontend/
  src/
    api/
    components/
    pages/
    router/
    stores/
    styles/
```

## 后端对接

开发环境通过 Vite 代理访问后端：

```text
http://127.0.0.1:5173 -> /api -> http://127.0.0.1:18080
```

生产构建输出到：

```text
backend/src/main/resources/static/vue-app
```

构建后可由 Spring Boot 托管：

```text
http://127.0.0.1:18080/vue-app/index.html
```

## 当前能力

- 登录 / 注册 / 退出
- 当前用户态持久化
- 知识库列表 / 创建 / 选择
- SSE 流式问答
- 引用来源展示
- 事件数、延迟、缓存命中、Token 指标展示
- 响应式三栏布局

## 运行命令

```powershell
cd D:\codex\ai-exercise\frontend
npm install
npm run dev -- --host 127.0.0.1 --port 5173
```

构建：

```powershell
npm run build
```
