/**
 * main.jsx - React 应用入口文件
 *
 * 职责：
 * 1. 将 React 应用挂载到 HTML 中的 #root 节点
 * 2. 使用 StrictMode 帮助发现潜在问题（开发模式下会双重渲染）
 * 3. 引入全局样式
 */
import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App.jsx'
import '@nutui/nutui-react/dist/style.css'
import './index.css'

// createRoot 是 React 18 的新 API，用于创建根节点并渲染应用
ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
)