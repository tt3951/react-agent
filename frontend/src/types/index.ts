/**
 * 后端 DTO / SSE Payload TypeScript 声明。
 * 与 Java 侧保持 1:1 对齐，修改时需同步后端 ChatMessageVO / EventPayloads 等。
 */

// ---------- 统一响应包装 ----------
export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageVO<T> {
  total: number
  pageNo: number
  pageSize: number
  records: T[]
}

// ---------- 会话 / 消息 ----------
export interface ChatSessionVO {
  id: string
  title: string
  createdAt: string
  updatedAt: string
}

export type MessageRole = 'system' | 'user' | 'assistant' | 'tool'

export interface ChatMessageVO {
  id: number
  seq: number
  role: MessageRole
  content: string
  toolName?: string | null
  createdAt: string
}

// ---------- 知识库 ----------
export interface KbDocumentVO {
  docId: string
  fileName: string
  fileSize: number
  mimeType: string
  chunkCount: number
  status: 'SUCCESS' | 'FAILED' | string
  errorMsg?: string | null
  createdAt: string
  updatedAt: string
}

// ---------- SSE 事件 ----------
export type AgentEventType =
  | 'meta'
  | 'thinking'
  | 'tool_call'
  | 'tool_result'
  | 'token'
  | 'sources'
  | 'done'
  | 'error'

export interface MetaPayload {
  sessionId: string
  messageId: string
  enableThinking: boolean
}

export interface ThinkingPayload {
  text: string
}

export interface ToolCallPayload {
  id: string
  tool: string
  arguments: string
}

export interface ToolResultPayload {
  id: string
  tool: string
  sources: unknown
}

export interface TokenPayload {
  delta: string
}

export interface SourceItem {
  type: 'web' | 'kb'
  tool: string
  title: string
  url?: string | null
  snippet?: string | null
  docId?: string | null
  chunkIndex?: number | null
  score?: number | null
}

export interface SourcesPayload {
  items: SourceItem[]
}

export interface DonePayload {
  inputTokens?: number | null
  outputTokens?: number | null
  totalTokens?: number | null
}

export interface ErrorPayload {
  code: string
  message: string
}

// ---------- 前端内部消息模型（UI 用） ----------
export interface ToolInvocation {
  id: string
  tool: string
  arguments: string
  sources: SourceItem[] | null
  status: 'calling' | 'done'
}

export interface UiMessage {
  /** 本地 uuid，用于 key */
  uid: string
  role: MessageRole
  /** 最终回答文本（流式累加） */
  text: string
  /** 思考过程（流式累加） */
  thinking: string
  /** 工具调用轨迹 */
  tools: ToolInvocation[]
  /** 最终汇总来源 */
  sources: SourceItem[]
  /** token 用量 */
  usage?: DonePayload
  /** 是否仍在流式输出 */
  streaming: boolean
  /** 错误信息（若有） */
  error?: string
  createdAt: number
}
