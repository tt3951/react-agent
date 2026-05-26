import { fetchEventSource, type EventSourceMessage } from '@microsoft/fetch-event-source'
import type {
  AgentEventType,
  DonePayload,
  ErrorPayload,
  MetaPayload,
  SourcesPayload,
  ThinkingPayload,
  TokenPayload,
  ToolCallPayload,
  ToolResultPayload
} from '@/types'

const BASE = import.meta.env.VITE_API_BASE_URL || '/api'

export interface StreamChatRequest {
  sessionId?: string | null
  message: string
  enableThinking?: boolean
}

export interface StreamChatHandlers {
  onMeta?: (p: MetaPayload) => void
  onThinking?: (p: ThinkingPayload) => void
  onToolCall?: (p: ToolCallPayload) => void
  onToolResult?: (p: ToolResultPayload) => void
  onToken?: (p: TokenPayload) => void
  onSources?: (p: SourcesPayload) => void
  onDone?: (p: DonePayload) => void
  onError?: (p: ErrorPayload) => void
  /** 网络级错误（连接断开 / 非 2xx） */
  onNetworkError?: (err: unknown) => void
  /** 流完全关闭时的回调（无论成功或失败） */
  onClose?: () => void
}

const KNOWN: Set<AgentEventType> = new Set([
  'meta',
  'thinking',
  'tool_call',
  'tool_result',
  'token',
  'sources',
  'done',
  'error'
])

/**
 * 发起一次流式对话。
 *
 * 实现说明：
 * - 原生 EventSource 不支持 POST，且无法设置 header，因此使用 Microsoft 的
 *   fetch-event-source，底层是 fetch + ReadableStream，完全遵循 SSE 协议。
 * - 返回 AbortController，调用方可通过 `controller.abort()` 主动中止。
 *
 * @param req 请求体
 * @param handlers 事件回调
 * @returns AbortController
 */
export const streamChat = (req: StreamChatRequest, handlers: StreamChatHandlers): AbortController => {
  const ctrl = new AbortController()

  fetchEventSource(`${BASE}/chat/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    },
    body: JSON.stringify({
      sessionId: req.sessionId || null,
      message: req.message,
      enableThinking: !!req.enableThinking
    }),
    signal: ctrl.signal,
    openWhenHidden: true,
    async onopen(response) {
      // 显式不校验 Content-Type：Vite 等开发期代理可能丢失 text/event-stream
      // 头部，但响应体仍然是 SSE 格式的，能被库正常解析。
      if (!response.ok) {
        const text = await response.text().catch(() => '')
        throw new Error(`HTTP ${response.status}: ${text || response.statusText}`)
      }
      if (import.meta.env.DEV) {
        console.debug('[sse] open', {
          status: response.status,
          contentType: response.headers.get('content-type')
        })
      }
    },
    onmessage(ev: EventSourceMessage) {
      const evtName = (ev.event || 'message') as AgentEventType
      if (!KNOWN.has(evtName)) {
        if (import.meta.env.DEV) console.debug('[sse] unknown event', ev.event, ev.data)
        return
      }
      let data: unknown = null
      try {
        data = ev.data ? JSON.parse(ev.data) : null
      } catch (e) {
        console.warn('[sse] parse failed', ev, e)
        return
      }
      if (import.meta.env.DEV && evtName !== 'token' && evtName !== 'thinking') {
        console.debug('[sse]', evtName, data)
      }
      switch (evtName) {
        case 'meta':
          handlers.onMeta?.(data as MetaPayload)
          break
        case 'thinking':
          handlers.onThinking?.(data as ThinkingPayload)
          break
        case 'tool_call':
          handlers.onToolCall?.(data as ToolCallPayload)
          break
        case 'tool_result':
          handlers.onToolResult?.(data as ToolResultPayload)
          break
        case 'token':
          handlers.onToken?.(data as TokenPayload)
          break
        case 'sources':
          handlers.onSources?.(data as SourcesPayload)
          break
        case 'done':
          handlers.onDone?.(data as DonePayload)
          break
        case 'error':
          handlers.onError?.(data as ErrorPayload)
          break
      }
    },
    onerror(err) {
      // 抛出后 fetch-event-source 会停止重试
      handlers.onNetworkError?.(err)
      throw err
    },
    onclose() {
      handlers.onClose?.()
    }
  }).catch((err) => {
    if ((err as Error)?.name !== 'AbortError') {
      handlers.onNetworkError?.(err)
    }
    handlers.onClose?.()
  })

  return ctrl
}
