import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { streamChat } from '@/api/chat'
import { listMessages } from '@/api/sessions'
import type {
  ChatMessageVO,
  SourceItem,
  ToolInvocation,
  UiMessage
} from '@/types'
import { uid } from '@/utils/uid'
import { useSessionStore } from './session'

/**
 * 聊天 Store
 * - 对当前会话维护前端展示用的 UiMessage[]
 * - 驱动 SSE 流，并把事件折叠到最后一条 assistant 消息上
 */
export const useChatStore = defineStore('chat', () => {
  const sessionStore = useSessionStore()

  const messages = ref<UiMessage[]>([])
  const streaming = ref(false)
  const enableThinking = ref(false)
  /** 当前流的 AbortController */
  let currentCtrl: AbortController | null = null
  /** 当前流归属的 sessionId（用于切换会话时判断是否还需要渲染） */
  let currentStreamSessionId: string | null = null

  /** 把后端历史消息转成前端 UiMessage */
  const fromHistory = (vo: ChatMessageVO): UiMessage | null => {
    // 不展示系统消息，避免干扰用户
    if (vo.role === 'system') return null

    const base = reactive<UiMessage>({
      uid: `hist-${vo.id}`,
      role: vo.role,
      text: '',
      thinking: '',
      tools: [],
      sources: [],
      streaming: false,
      createdAt: new Date(vo.createdAt).getTime() || Date.now()
    })

    try {
      const payload = JSON.parse(vo.content)
      if (vo.role === 'user') {
        const t = Array.isArray(payload?.contents)
          ? payload.contents.map((c: { text?: string }) => c?.text ?? '').join('')
          : (payload?.text ?? vo.content)
        base.text = t
      } else if (vo.role === 'assistant') {
        base.text = payload?.text ?? ''
      } else if (vo.role === 'tool') {
        const contents = Array.isArray(payload?.contents) ? payload.contents : []
        const text = contents.map((c: { text?: string }) => c?.text ?? '').join('')
        base.tools = [
          {
            id: payload?.id ?? uid(),
            tool: payload?.toolName ?? vo.toolName ?? 'unknown',
            arguments: '',
            sources: parseHistoryToolSources(payload?.toolName ?? vo.toolName, text),
            status: 'done'
          }
        ]
      }
    } catch {
      base.text = vo.content
    }
    return base
  }

  /** 历史回放时，把 tool 消息里序列化过的 sources 尽力还原 */
  const parseHistoryToolSources = (toolName: string | undefined | null, raw: string): SourceItem[] => {
    try {
      const arr = JSON.parse(raw)
      if (!Array.isArray(arr)) return []
      return arr.map((o: Record<string, unknown>): SourceItem => {
        if (toolName === 'searchWeb') {
          return {
            type: 'web',
            tool: 'searchWeb',
            title: (o.title as string) || '',
            url: (o.url as string) || null,
            snippet: (o.snippet as string) || null,
            score: (o.score as number) ?? null
          }
        }
        if (toolName === 'searchKnowledgeBase') {
          return {
            type: 'kb',
            tool: 'searchKnowledgeBase',
            title: (o.fileName as string) || (o.docId as string) || '',
            snippet: (o.content as string) || null,
            docId: (o.docId as string) || null,
            chunkIndex: (o.chunkIndex as number) ?? null,
            score: (o.score as number) ?? null
          }
        }
        return {
          type: 'web',
          tool: toolName ?? 'unknown',
          title: JSON.stringify(o).slice(0, 80)
        }
      })
    } catch {
      return []
    }
  }

  const loadHistory = async (sessionId: string) => {
    const list = await listMessages(sessionId)
    messages.value = list
      .map((m) => fromHistory(m))
      .filter((m): m is UiMessage => m !== null)
  }

  const resetView = () => {
    messages.value = []
  }

  /** 发送一条消息并启动 SSE 流 */
  const send = (userText: string) => {
    if (streaming.value) return
    const sid = sessionStore.currentSessionId
    currentStreamSessionId = sid

    // 1) push 用户消息
    const userMsg = reactive<UiMessage>({
      uid: uid(),
      role: 'user',
      text: userText,
      thinking: '',
      tools: [],
      sources: [],
      streaming: false,
      createdAt: Date.now()
    })
    messages.value.push(userMsg)

    // 2) push 占位的 assistant 消息
    // 关键：必须用 reactive() 包装。直接 push 普通对象时，闭包里的 botMsg 引用
    // 仍是原始对象，对其属性的修改不会被 Vue 响应式系统捕获，导致视图不更新
    // （症状：流式 token 已到达但页面始终显示"思考中"，刷新后才能看到结果）。
    const botMsg = reactive<UiMessage>({
      uid: uid(),
      role: 'assistant',
      text: '',
      thinking: '',
      tools: [],
      sources: [],
      streaming: true,
      createdAt: Date.now()
    })
    messages.value.push(botMsg)
    streaming.value = true

    const update = (fn: (m: UiMessage) => void) => {
      // 确保在切换会话后不再写入旧 botMsg
      if (currentStreamSessionId !== sessionStore.currentSessionId && sessionStore.currentSessionId !== null) {
        return
      }
      fn(botMsg)
    }

    currentCtrl = streamChat(
      { sessionId: sid, message: userText, enableThinking: enableThinking.value },
      {
        onMeta: (p) => {
          // 首次提交（sid 为空）时，把后端分配的 sessionId 落到 store 与列表
          if (!sid) {
            sessionStore.upsertSessionFromMeta(p.sessionId, userText)
            currentStreamSessionId = p.sessionId
          }
        },
        onThinking: (p) => {
          update((m) => {
            m.thinking += p.text
          })
        },
        onToolCall: (p) => {
          update((m) => {
            const inv: ToolInvocation = {
              id: p.id,
              tool: p.tool,
              arguments: p.arguments,
              sources: null,
              status: 'calling'
            }
            m.tools.push(inv)
          })
        },
        onToolResult: (p) => {
          update((m) => {
            const inv = m.tools.find((t) => t.id === p.id)
            if (inv) {
              inv.status = 'done'
              inv.sources = normalizeSources(p.tool, p.sources)
            }
          })
        },
        onToken: (p) => {
          update((m) => {
            m.text += p.delta
          })
        },
        onSources: (p) => {
          update((m) => {
            m.sources = p.items || []
          })
        },
        onDone: (p) => {
          update((m) => {
            m.usage = p
            m.streaming = false
          })
          streaming.value = false
        },
        onError: (p) => {
          update((m) => {
            m.error = p.message
            m.streaming = false
          })
          streaming.value = false
        },
        onNetworkError: (e) => {
          update((m) => {
            m.error = (e as Error)?.message || '连接中断'
            m.streaming = false
          })
          streaming.value = false
        },
        onClose: () => {
          if (streaming.value) {
            // 没有 done / error 的情况下兜底关闭
            update((m) => {
              m.streaming = false
            })
            streaming.value = false
          }
          currentCtrl = null
        }
      }
    )
  }

  const stop = () => {
    currentCtrl?.abort()
    currentCtrl = null
    streaming.value = false
    const last = messages.value[messages.value.length - 1]
    if (last && last.role === 'assistant') {
      last.streaming = false
      if (!last.text && !last.thinking && last.tools.length === 0) {
        last.text = '（已取消）'
      }
    }
  }

  return {
    messages,
    streaming,
    enableThinking,
    send,
    stop,
    loadHistory,
    resetView
  }
})

/**
 * 把后端透传的 sources（JsonNode）归一化为 SourceItem[]。
 */
const normalizeSources = (tool: string, raw: unknown): SourceItem[] => {
  if (!Array.isArray(raw)) return []
  return (raw as Record<string, unknown>[]).map((o): SourceItem => {
    if (tool === 'searchWeb') {
      return {
        type: 'web',
        tool,
        title: (o.title as string) || '',
        url: (o.url as string) || null,
        snippet: (o.snippet as string) || null,
        score: (o.score as number) ?? null
      }
    }
    if (tool === 'searchKnowledgeBase') {
      return {
        type: 'kb',
        tool,
        title: (o.fileName as string) || (o.docId as string) || '',
        snippet: (o.content as string) || null,
        docId: (o.docId as string) || null,
        chunkIndex: (o.chunkIndex as number) ?? null,
        score: (o.score as number) ?? null
      }
    }
    return { type: 'web', tool, title: JSON.stringify(o).slice(0, 80) }
  })
}
