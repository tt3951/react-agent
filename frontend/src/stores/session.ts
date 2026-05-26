import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  createSession as apiCreate,
  deleteSession as apiDelete,
  listSessions,
  renameSession as apiRename
} from '@/api/sessions'
import type { ChatSessionVO } from '@/types'

/**
 * 会话列表 Store
 * - 维护左侧会话列表
 * - 维护当前选中会话 id（sessionId === null 表示"新对话"，等待后端 meta 事件自动分配）
 */
export const useSessionStore = defineStore('session', () => {
  const sessions = ref<ChatSessionVO[]>([])
  const currentSessionId = ref<string | null>(null)
  const loading = ref(false)

  const currentSession = computed<ChatSessionVO | null>(() =>
    sessions.value.find((s) => s.id === currentSessionId.value) ?? null
  )

  const refresh = async () => {
    loading.value = true
    try {
      const page = await listSessions(1, 100)
      sessions.value = page.records
      // 若当前选中的会话已被删除，清空选中
      if (currentSessionId.value && !sessions.value.some((s) => s.id === currentSessionId.value)) {
        currentSessionId.value = null
      }
    } finally {
      loading.value = false
    }
  }

  /**
   * 开启"新对话"。不向后端创建，仅将选中置空；
   * 真正创建由首条用户消息的 SSE /chat/stream 驱动 ensureSession。
   */
  const startNew = () => {
    currentSessionId.value = null
  }

  const select = (id: string) => {
    currentSessionId.value = id
  }

  /**
   * SSE meta 事件回调：把后端分配的 sessionId 落到 store，
   * 并在列表中插入占位（若尚未返回）。
   */
  const upsertSessionFromMeta = (sessionId: string, firstUserMessage: string) => {
    currentSessionId.value = sessionId
    if (!sessions.value.some((s) => s.id === sessionId)) {
      const title = (firstUserMessage || '新对话').slice(0, 30)
      sessions.value.unshift({
        id: sessionId,
        title,
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString()
      })
    }
  }

  const rename = async (id: string, title: string) => {
    const updated = await apiRename(id, title)
    const idx = sessions.value.findIndex((s) => s.id === id)
    if (idx >= 0) sessions.value[idx] = updated
  }

  const remove = async (id: string) => {
    await apiDelete(id)
    sessions.value = sessions.value.filter((s) => s.id !== id)
    if (currentSessionId.value === id) currentSessionId.value = null
  }

  const createExplicit = async (title?: string) => {
    const s = await apiCreate(title)
    sessions.value.unshift(s)
    currentSessionId.value = s.id
    return s
  }

  return {
    sessions,
    currentSessionId,
    currentSession,
    loading,
    refresh,
    startNew,
    select,
    upsertSessionFromMeta,
    rename,
    remove,
    createExplicit
  }
})
