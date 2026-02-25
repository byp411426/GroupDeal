/**
 * App.jsx - 应用根组件，负责路由配置
 *
 * 使用 React Router v6 进行页面路由管理：
 * - /          → 商品详情页（首页）
 * - /login     → 登录页
 * - /orders    → 订单列表页
 *
 * BrowserRouter：使用 HTML5 History API 实现路由，URL 更美观
 * Routes：路由容器，只渲染第一个匹配的路由
 * Route：单条路由规则，path 是 URL 路径，element 是对应的组件
 */
import React from 'react'
import { BrowserRouter, Routes, Route } from 'react-router-dom'
import ProductPage from './pages/ProductPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import OrderListPage from './pages/OrderListPage.jsx'

function App() {
  return (
    // BrowserRouter 提供路由上下文，所有路由组件必须在其内部
    <BrowserRouter>
      <Routes>
        {/* 首页：商品详情页 */}
        <Route path="/" element={<ProductPage />} />
        {/* 登录页 */}
        <Route path="/login" element={<LoginPage />} />
        {/* 订单列表页 */}
        <Route path="/orders" element={<OrderListPage />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
