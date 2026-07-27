import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Vite 构建配置
// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 3000,
    strictPort: true,
    proxy: {
      // GroupDeal 后端
      '/api': {
        target: 'http://127.0.0.1:18093',
        changeOrigin: true,
      },
      // s-pay-mall 支付商城
      '/mall-api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/mall-api/, ''),
        configure: (proxy) => {
          proxy.on('error', (err, _req, res) => {
            // 商城挂掉时避免返回空 body，导致前端 res.json() 报 Unexpected end of JSON input
            if (res && !res.headersSent) {
              res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' })
              res.end(JSON.stringify({
                code: '0001',
                info: '商城支付服务未启动（8080）。请先启动 s-pay-mall-ddd',
                data: null,
              }))
            }
            console.error('[mall-api proxy]', err.message)
          })
        },
      },
    },
  },
  preview: {
    port: 3000,
  },
})
