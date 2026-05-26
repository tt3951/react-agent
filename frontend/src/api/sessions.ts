import { del, get, patch, post } from './http'
import type { ChatMessageVO, ChatSessionVO, PageVO } from '@/types'

/** POST /api/sessions */
export const createSession = (title?: string): Promise<ChatSessionVO> =>
  post<ChatSessionVO>('/sessions', title ? { title } : {})

/** GET /api/sessions */
export const listSessions = (pageNo = 1, pageSize = 50): Promise<PageVO<ChatSessionVO>> =>
  get<PageVO<ChatSessionVO>>('/sessions', { pageNo, pageSize })

/** PATCH /api/sessions/{id} */
export const renameSession = (id: string, title: string): Promise<ChatSessionVO> =>
  patch<ChatSessionVO>(`/sessions/${encodeURIComponent(id)}`, { title })

/** DELETE /api/sessions/{id} */
export const deleteSession = (id: string): Promise<void> =>
  del<void>(`/sessions/${encodeURIComponent(id)}`)

/** GET /api/sessions/{id}/messages */
export const listMessages = (id: string): Promise<ChatMessageVO[]> =>
  get<ChatMessageVO[]>(`/sessions/${encodeURIComponent(id)}/messages`)
