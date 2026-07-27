/**
 * App.jsx - 应用根组件，负责路由配置
 *
 * 路由结构：
 * MainLayout（底部 TabBar）
 * ├── /           首页
 * ├── /ranking    拼团榜
 * ├── /notice     消息中心
 * └── /mine       我的
 *
 * 二级页（无 TabBar，顶部 NavBar 返回）：
 * /product/:goodsId /orders /points /friends /login /dashboard /risk-logs
 */
import React, { useEffect } from 'react'
import { BrowserRouter, Navigate, Routes, Route } from 'react-router-dom'
import MainLayout from './components/MainLayout.jsx'
import HomePage from './pages/HomePage.jsx'
import RankingPage from './pages/RankingPage.jsx'
import NoticePage from './pages/NoticePage.jsx'
import ProfilePage from './pages/ProfilePage.jsx'
import ProductPage from './pages/ProductPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import OrderListPage from './pages/OrderListPage.jsx'
import PointsPage from './pages/PointsPage.jsx'
import FriendsPage from './pages/FriendsPage.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import RiskLogsPage from './pages/RiskLogsPage.jsx'
import MerchantGoodsPage from './pages/MerchantGoodsPage.jsx'
import { getCurrentUser, getUserRole } from './utils/auth.js'

function RoleRoute({ roles, children }) {
  if (!getCurrentUser()) {
    return <Navigate to="/login" replace />
  }
  if (!roles.includes(getUserRole())) {
    return <Navigate to="/mine" replace />
  }
  return children
}

function App() {
  // 支付宝支付完成后 return_url 会把"支付新窗口"跳回商城，
  // 检测到是脚本打开的窗口且带支付回跳参数时，自动关闭该窗口，避免屏幕上遗留两个页面
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const isAlipayReturn = params.has('out_trade_no') || params.has('trade_no')
    if (isAlipayReturn && window.opener) {
      window.close()
    }
  }, [])

  return (
    <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Routes>
        {/* 主框架：底部 TabBar 的四个主 Tab */}
        <Route element={<MainLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/ranking" element={
            <RoleRoute roles={['USER', 'MERCHANT', 'ADMIN']}>
              <RankingPage />
            </RoleRoute>
          } />
          <Route path="/notice" element={<NoticePage />} />
          <Route path="/mine" element={<ProfilePage />} />
        </Route>

        {/* 二级页 */}
        <Route path="/product/:goodsId" element={<ProductPage />} />
        <Route path="/orders" element={<OrderListPage />} />
        <Route path="/points" element={<PointsPage />} />
        <Route
          path="/friends"
          element={<RoleRoute roles={['USER']}><FriendsPage /></RoleRoute>}
        />
        <Route
          path="/dashboard"
          element={<RoleRoute roles={['MERCHANT', 'ADMIN']}><DashboardPage /></RoleRoute>}
        />
        <Route
          path="/risk-logs"
          element={<RoleRoute roles={['ADMIN']}><RiskLogsPage /></RoleRoute>}
        />
        <Route
          path="/merchant/goods"
          element={<RoleRoute roles={['MERCHANT', 'ADMIN']}><MerchantGoodsPage /></RoleRoute>}
        />
        <Route path="/login" element={<LoginPage />} />

        {/* 兜底：未匹配路径回首页 */}
        <Route path="*" element={<HomePage />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
