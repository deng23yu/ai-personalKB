# Phase 17：书香知识氛围 Scholar Desk 前端重设计文档 v1.0

## 1. 设计方向

本阶段将前端从高科技 Command Deck 风格切换为 **书香知识工作台**：

- 纸张质感背景
- 墨色文字层级
- 深绿、藏青、铜色点缀
- 书脊式品牌标识
- 数字藏书阁 / 研究书桌气质
- 更适合个人知识库、文献阅读、AI 问答和资料整理

为了避免变成单调米色页面，本版使用深墨色结构、青灰辅助色和少量铜色强调，保留足够的工具感和现代 SaaS 信息密度。

## 2. 访问地址

构建输出：

```text
backend/src/main/resources/static/scholar-desk
```

后端托管访问地址：

```text
http://127.0.0.1:18080/scholar-desk/index.html
```

## 3. 保留能力

页面功能沿用上一版完整工作台能力：

- 登录 / 注册 / 退出
- API Base 配置
- 知识库列表 / 创建 / 选择
- SSE 流式问答
- 引用来源展示
- Token、延迟、缓存、事件数状态展示
- 文档上传、列表、重试、删除
- 历史会话、消息查看、恢复、删除
- 管理后台入口
- 管理员用户、文档、任务、AI 日志、用量、索引状态查看
- 管理员索引重建

## 4. 验证

已通过：

```powershell
cd D:\codex\ai-exercise\frontend
npm install
npm run build
```
