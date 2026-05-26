import axios, { type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse } from '@/types'

/**
 * 全局 axios 实例：
 * - 统一 baseURL（开发环境走 Vite 代理 `/api`）
 * - 30s 超时（文件上传等重操作在调用点单独覆盖）
 * - 响应拦截：对 {code, message, data} 包装自动解包
 */
export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30_000,
  headers: { 'Content-Type': 'application/json' }
})

http.interceptors.response.use(
  (resp: AxiosResponse<ApiResponse<unknown>>) => {
    const body = resp.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 0) {
        ElMessage.error(body.message || '请求失败')
        return Promise.reject(new Error(body.message || `code=${body.code}`))
      }
      // 把 ApiResponse.data 直接抽出，方便调用端少写 .data.data
      resp.data = body.data as never
    }
    return resp
  },
  (err) => {
    const status = err?.response?.status
    const msg = err?.response?.data?.message || err.message || '网络异常'
    ElMessage.error(status ? `[${status}] ${msg}` : msg)
    return Promise.reject(err)
  }
)

/** 便捷方法：与拦截器配合后，返回值即 data */
export const get = async <T>(url: string, params?: Record<string, unknown>): Promise<T> => {
  const resp = await http.get<T>(url, { params })
  return resp.data
}

export const post = async <T>(url: string, body?: unknown): Promise<T> => {
  const resp = await http.post<T>(url, body)
  return resp.data
}

export const patch = async <T>(url: string, body?: unknown): Promise<T> => {
  const resp = await http.patch<T>(url, body)
  return resp.data
}

export const del = async <T>(url: string): Promise<T> => {
  const resp = await http.delete<T>(url)
  return resp.data
}
