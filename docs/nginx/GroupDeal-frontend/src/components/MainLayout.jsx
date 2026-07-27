/**
 * MainLayout.jsx - 主框架布局
 *
 * 职责：
 * 1. 底部 TabBar 导航（首页/拼团榜/消息/我的）
 * 2. 未读消息数 Badge 轮询（30 秒）
 * 3. 登录守卫：未登录跳转登录页
 * 4. 通过 Outlet 渲染当前子路由页面
 */
import React, { useEffect, useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Tabbar } from '@nutui/nutui-react'
import { Home, Notice, Star, User } from '@nutui/icons-react'
import { getCurrentUser } from '../utils/auth.js'
import { queryUnreadCount } from '../api/social.js'
import './MainLayout.css'

const TABS = [
  { path: '/', title: '首页', Icon: Home },
  { path: '/ranking', title: '拼团榜', Icon: Star },
  { path: '/notice', title: '消息', Icon: Notice },
  { path: '/mine', title: '我的', Icon: User },
]

function MainLayout() {
  const navigate = useNavigate()
  const location = useLocation()
  const currentUser = getCurrentUser()
  const [unread, setUnread] = useState(0)

  const activeIndex = Math.max(0, TABS.findIndex(t => t.path === location.pathname))

  // 登录守卫
  useEffect(() => {
    if (!currentUser) {
      navigate('/login', { state: { from: location.pathname }, replace: true })
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // 未读消息数轮询
  useEffect(() => {
    if (!currentUser?.username) return undefined
    let mounted = true
    const load = async () => {
      try {
        const count = await queryUnreadCount(currentUser.username)
        if (mounted) setUnread(count || 0)
      } catch (e) {
        // 静默失败，不打断用户操作
      }
    }
    load()
    const timer = setInterval(load, 30000)
    return () => {
      mounted = false
      clearInterval(timer)
    }
  }, [currentUser?.username, location.pathname])

  if (!currentUser) return null

  return (
    <div className="main-layout">
      <div className="main-content">
        <Outlet />
      </div>
      <Tabbar
        fixed
        safeArea
        value={activeIndex}
        activeColor="#ff6a3d"
        onSwitch={(index) => navigate(TABS[index].path)}
      >
        {TABS.map(({ path, title, Icon }) => (
          <Tabbar.Item
            key={path}
            title={title}
            icon={<Icon />}
            value={path === '/notice' && unread > 0 ? String(unread) : undefined}
          />
        ))}
      </Tabbar>
    </div>
  )
}

export default MainLayout
