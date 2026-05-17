# Phase 16：高科技 Command Deck 前端重建设计文档 v1.0

## 1. 设计方向

本阶段重新设计前端页面，采用 **高级科技控制台风**：

- OLED 深色底色
- 精密网格背景
- 低饱和青绿色微光
- 细线 HUD 面板
- 高对比但不过度霓虹
- 数据密集型 AI Command Center 布局

避免：

- 普通后台模板感
- 大面积紫蓝渐变
- 廉价赛博朋克发光按钮
- 过圆卡片和无意义装饰

## 2. 技术栈

- Vue 3
- Vite
- TypeScript
- Pinia
- Vue Router

## 3. 工程位置

```text
frontend/
```

构建输出：

```text
backend/src/main/resources/static/command-deck
```

后端托管访问地址：

```text
http://127.0.0.1:18080/command-deck/index.html
```

## 4. 页面能力

当前 Command Deck 覆盖：

- 登录 / 注册 / 退出
- API Base 配置
- 知识库列表 / 创建 / 选择
- SSE 流式问答
- 引用来源展示
- Token、延迟、缓存、事件数遥测
- 文档上传
- 文档列表、状态、重试、删除
- 历史会话列表、消息查看、恢复、删除
- 管理后台入口
- 管理员用户、文档、任务、AI 日志、用量、索引状态查看
- 管理员索引重建

## 5. 运行命令

开发：

```powershell
cd D:\codex\ai-exercise\frontend
npm run dev -- --host=127.0.0.1 --port=5173
```

构建：

```powershell
npm run build
```

## 6. 验证

已执行并通过：

```powershell
npm install
npm run build
```
