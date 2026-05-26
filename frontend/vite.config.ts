import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

/**
 * Vite 配置
 * - 开发端口 5173
 * - /api 代理到后端 Spring Boot (localhost:8080)
 * - 对 SSE 端点 /api/chat/stream 做特殊处理：禁超时 / 关压缩 / 立即 flush headers，
 *   避免 http-proxy 在 Node 端把流缓冲到响应结束才一次性下发。
 */
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        ws: false,
        // SSE 长连接：禁用客户端 / 后端两侧的代理超时（默认 120s 会切断流）
        timeout: 0,
        proxyTimeout: 0,
        configure: (proxy) => {
          proxy.on('proxyReq', (proxyReq, req) => {
            // 对 SSE 端点强制关闭压缩，避免 gzip 缓冲
            if (req.url?.includes('/chat/stream')) {
              proxyReq.setHeader('Accept-Encoding', 'identity')
              proxyReq.setHeader('X-Accel-Buffering', 'no')
            }
          })
          proxy.on('proxyRes', (proxyRes, req, res) => {
            if (!req.url?.includes('/chat/stream')) return
            // 关键：Vite 6 的 http-proxy 在 proxyRes.headers 上改是无效的，
            // 因为 Vite dev server 内部中间件链会重写响应头。必须用 res.setHeader
            // 直接写到原始 ServerResponse，并立即 flush，避免 SSE 必需的
            // Content-Type / Cache-Control 被吃掉，导致浏览器侧 fetch-event-source
            // 拒绝识别为事件流（curl 可见但浏览器 onmessage 永远不触发）。
            const ct = proxyRes.headers['content-type'] || 'text/event-stream;charset=UTF-8'
            res.setHeader('Content-Type', ct)
            res.setHeader('Cache-Control', 'no-cache, no-store, no-transform, must-revalidate')
            res.setHeader('Pragma', 'no-cache')
            res.setHeader('X-Accel-Buffering', 'no')
            res.setHeader('Content-Encoding', 'identity')
            res.setHeader('Connection', 'keep-alive')
            res.removeHeader('Content-Length')
            res.flushHeaders?.()
          })
        }
      }
    }
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    target: 'es2020',
    chunkSizeWarningLimit: 1500
  }
})
