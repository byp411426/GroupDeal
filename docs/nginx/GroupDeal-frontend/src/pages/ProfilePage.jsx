import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Dialog, Toast } from '@nutui/nutui-react'
import {
  Coupon,
  List2,
  Marshalling,
  Order,
  Star,
  User,
} from '@nutui/icons-react'
import { queryMarketingOverview } from '../api/marketing.js'
import { queryUserRanking } from '../api/social.js'
import { getCurrentUser, getUserRole, logout } from '../utils/auth.js'
import './ProfilePage.css'

const ROLE_ENTRIES = {
  USER: [
    { key: 'orders', title: '我的订单', path: '/orders', Icon: Order },
    { key: 'points', title: '积分中心', path: '/points', Icon: Coupon },
    { key: 'friends', title: '我的好友', path: '/friends', Icon: User },
    { key: 'ranking', title: '拼团榜', path: '/ranking', Icon: Star },
  ],
  MERCHANT: [
    { key: 'goods', title: '商品管理', path: '/merchant/goods', Icon: Marshalling },
    { key: 'dashboard', title: '数据看板', path: '/dashboard', Icon: Star },
    { key: 'orders', title: '我的订单', path: '/orders', Icon: Order },
  ],
  ADMIN: [
    { key: 'dashboard', title: '数据看板', path: '/dashboard', Icon: Marshalling },
    { key: 'risk', title: '风控日志', path: '/risk-logs', Icon: List2 },
    { key: 'goods', title: '商品管理', path: '/merchant/goods', Icon: Star },
  ],
}

const ROLE_LABELS = {
  USER: '乐拼会员',
  MERCHANT: '商家',
  ADMIN: '平台小二',
}

function ProfilePage() {
  const navigate = useNavigate()
  const currentUser = getCurrentUser()
  const userId = currentUser?.username
  const role = getUserRole()
  const roleLabel = ROLE_LABELS[role] || '乐拼会员'
  const entries = ROLE_ENTRIES[role] || ROLE_ENTRIES.USER

  const [overview, setOverview] = useState(null)
  const [myRank, setMyRank] = useState(null)

  useEffect(() => {
    if (!userId) return
    queryMarketingOverview(userId)
      .then(setOverview)
      .catch(() => setOverview(null))
    queryUserRanking(userId, 'group_buy_count')
      .then(setMyRank)
      .catch(() => setMyRank(null))
  }, [userId])

  const handleLogout = () => {
    Dialog.confirm({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      onConfirm: () => {
        logout()
        Toast.show({ content: '已退出登录' })
        navigate('/login', { replace: true })
      },
    })
  }

  return (
    <div className="profile-page tab-page page-narrow">
      <section className="profile-card">
        <div className="profile-avatar">
          {userId ? userId.slice(0, 1).toUpperCase() : '?'}
        </div>
        <div className="profile-info">
          <h1 className="profile-name">{currentUser?.nickname || userId}</h1>
          <p className="profile-desc">{roleLabel} · 好物一起拼更划算</p>
        </div>
      </section>

      {role === 'USER' && (
        <section className="profile-stats">
          <div className="profile-stat" onClick={() => navigate('/points')}>
            <strong>{overview?.availablePoints ?? '-'}</strong>
            <span>可用积分</span>
          </div>
          <div className="profile-stat" onClick={() => navigate('/points')}>
            <strong>{overview?.availableCouponCount ?? '-'}</strong>
            <span>优惠券</span>
          </div>
          <div className="profile-stat" onClick={() => navigate('/ranking')}>
            <strong>{myRank?.rank > 0 ? `第${myRank.rank}名` : '-'}</strong>
            <span>拼团榜</span>
          </div>
        </section>
      )}

      <section className="profile-grid">
        <div className="profile-entries">
          {entries.map(({ key, title, path, Icon }) => (
            <div key={key} className="profile-entry" onClick={() => navigate(path)}>
              <div className="profile-entry-icon">
                <Icon width={24} height={24} color="#ff6a3d" />
              </div>
              <span className="profile-entry-text">{title}</span>
            </div>
          ))}
        </div>
      </section>

      <div className="profile-logout">
        <Button block onClick={handleLogout}>退出登录</Button>
      </div>
    </div>
  )
}

export default ProfilePage
