# ReAct Agent · 前端

基于 **Vue 3 + TypeScript + Vite + Element Plus + Pinia** 的 ReAct Agent Web UI。

## 功能

- 流式对话（SSE）：实时渲染 **token / 思考过程 / 工具调用 / 数据来源**
- 会话管理：新建 / 切换 / 重命名 / 删除，历史消息自动回放
- 知识库管理：上传文档（PDF / Word / TXT / Markdown / …）、列表、删除
- Markdown + 代码高亮渲染（markdown-it + highlight.js）
- 思考过程 / 工具调用结果可折叠
- Token 用量统计
- 优雅的停止 / 错误提示 / 空态

## 技术栈

| 领域 | 方案 |
|---|---|
| 框架 | Vue 3.5 (Composition API + `<script setup>`) |
| 构建 | Vite 6 |
| 语言 | TypeScript 5 (strict) |
| 状态 | Pinia 2 |
| 路由 | Vue Router 4 |
| UI | Element Plus 2.9 + 自研样式 |
| HTTP | axios |
| SSE | `@microsoft/fetch-event-source`（支持 POST / header / abort） |
| Markdown | markdown-it + highlight.js |
| 时间 | dayjs |

## 目录结构

```
src/
├── api/          # REST / SSE 调用封装
├── stores/       # Pinia stores（session / chat / kb）
├── components/
│   ├── layout/   # AppLayout / SessionSidebar
│   └── chat/     # MessageList / Bubble / Thinking / ToolCall / Sources / ...
├── views/        # ChatView / KbView
├── router/       # 路由
├── types/        # 后端 DTO + SSE payload 类型（与 Java 对齐）
├── utils/        # markdown / time / uid
└── styles/       # 全局 SCSS + 设计令牌
```

## 快速开始

```bash
# 1. 安装依赖
cd frontend
npm install

# 2. 启动开发服务（默认 5173，/api 代理到 localhost:8080）
npm run dev

# 3. 生产构建
npm run build
```

## 与后端联调

开发模式下，Vite 会把 `/api/**` 代理到 `http://localhost:8080`。启动后端 Spring Boot + Docker Compose 基础设施（MySQL / Milvus）即可直接访问前端。

若需变更后端地址，修改根目录下的 `.env.development`：

```
VITE_API_BASE_URL=/api
```

或在 `vite.config.ts` 内调整 `proxy.target`。

## 生产部署

推荐把 `npm run build` 产物（`dist/`）复制到 Spring Boot 的 `src/main/resources/static/`，实现**同源部署 / 零 CORS**；或用 Nginx 同时反代前端和后端。

## SSE 事件协议

前端严格对齐后端 `AgentEventType`：

| event | data | 用途 |
|---|---|---|
| `meta` | `{ sessionId, messageId, enableThinking }` | 会话/消息元数据 |
| `thinking` | `{ text }` | 模型思考增量 |
| `tool_call` | `{ id, tool, arguments }` | 工具调用开始 |
| `tool_result` | `{ id, tool, sources }` | 工具调用结果 |
| `token` | `{ delta }` | 最终回答 token 增量 |
| `sources` | `{ items: SourceItem[] }` | 最终数据来源汇总 |
| `done` | `{ inputTokens, outputTokens, totalTokens }` | 流结束 |
| `error` | `{ code, message }` | 流内错误 |
