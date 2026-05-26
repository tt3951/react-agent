import { del, get, http } from './http'
import type { KbDocumentVO, PageVO } from '@/types'

/** GET /api/kb/documents */
export const listKbDocuments = (pageNo = 1, pageSize = 20): Promise<PageVO<KbDocumentVO>> =>
  get<PageVO<KbDocumentVO>>('/kb/documents', { pageNo, pageSize })

/** DELETE /api/kb/documents/{docId} */
export const deleteKbDocument = (docId: string): Promise<void> =>
  del<void>(`/kb/documents/${encodeURIComponent(docId)}`)

/** POST /api/kb/documents (multipart) */
export const uploadKbDocument = async (
  file: File,
  onProgress?: (percent: number) => void
): Promise<KbDocumentVO> => {
  const form = new FormData()
  form.append('file', file)
  const resp = await http.post<KbDocumentVO>('/kb/documents', form, {
    // 不强制 multipart 的 Content-Type，让浏览器自动带上 boundary
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 10 * 60_000,
    onUploadProgress: (e) => {
      if (onProgress && e.total) onProgress(Math.round((e.loaded / e.total) * 100))
    }
  })
  return resp.data
}
