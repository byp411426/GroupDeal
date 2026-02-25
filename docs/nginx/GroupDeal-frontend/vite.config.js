import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Vite 构建配置
// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 3000,  // 开发服务器端口
    open: true   // 启动时自动打开浏览器
  },
  preview: {
    port: 3000   // 生产预览端口
  },
})
