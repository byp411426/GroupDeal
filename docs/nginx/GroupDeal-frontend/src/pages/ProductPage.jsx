/**
 * ProductPage.jsx - 商品详情页（核心页面）
 *
 * 新增功能：
 * 1. 导航栏登录/退出按钮（基于 Cookie 状态动态显示）
 * 2. 拼团人数进度条（带入场动画）
 * 3. 支付成功彩带庆祝动画（Confetti）
 * 4. 实时购买通知浮窗（PurchaseTicker）
 * 5. 购买按钮脉冲光晕效果（CSS animation）
 */
import React, { useState, useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import Carousel from '../components/Carousel.jsx'
import PaymentModal from '../components/PaymentModal.jsx'
import Confetti from '../components/Confetti.jsx'
import PurchaseTicker from '../components/PurchaseTicker.jsx'
import { isLoggedIn, getCurrentUser, logout } from '../utils/auth.js'
import { queryGroupBuyMarketConfig, lockMarketPayOrder } from '../api/product.js'
import { GROUP_BUY_NOTIFY_URL } from '../config/env.js'
import './ProductPage.css'

// ── 静态数据 ──────────────────────────────────────────────────

const PRODUCT_IMAGES = [
  { src: '/images/sku-13811216-01.png', alt: '商品图1' },
  { src: '/images/sku-13811216-02.png', alt: '商品图2' },
  { src: '/images/sku-13811216-03.png', alt: '商品图3' },
]

const PRODUCT_INFO = {
  name: '手写MyBatis：渐进式源码实践（全彩）',
  groupPrice: 80,
  originalPrice: 100,
  promoBanner: '大促优惠！直降¥20，76人再抢，参与马上抢到',
  // 拼团进度：当前人数 / 目标人数
  groupCurrent: 76,
  groupTarget: 100,
}

const INITIAL_GROUPS = [
  { id: 1, username: '小傅哥', avatar: '👨‍💻', remainSeconds: 359 },
  { id: 2, username: '李二狗', avatar: '🧑', remainSeconds: 359 },
  { id: 3, username: '张小花', avatar: '👩', remainSeconds: 280 },
]

// ── 工具函数 ──────────────────────────────────────────────────

/** 秒数 → mm:ss 格式 */
function formatTime(seconds) {
  const m = Math.floor(seconds / 60).toString().padStart(2, '0')
  const s = (seconds % 60).toString().padStart(2, '0')
  return `${m}:${s}`
}

/** 生成唯一的外部交易单号（12位数字） */
function generateOutTradeNo() {
  const timestamp = Date.now().toString().slice(-8)
  const random = Math.floor(Math.random() * 10000).toString().padStart(4, '0')
  return `${timestamp}${random}`
}

/** 时间字符串 "HH:MM:SS" → 秒数 */
function parseTimeToSeconds(timeStr) {
  if (!timeStr || timeStr === '已结束') return 0
  const parts = timeStr.split(':')
  if (parts.length === 3) {
    const [h, m, s] = parts.map(Number)
    return h * 3600 + m * 60 + s
  }
  return 0
}

// ── 子组件：拼团进度条 ────────────────────────────────────────

/**
 * GroupProgress - 拼团人数进度条
 *
 * 视觉效果：
 * - 进度条从 0 动画填充到实际百分比（CSS transition）
 * - 显示当前人数和目标人数
 * - 进度超过 70% 时进度条变为橙红色（urgency 效果）
 *
 * @param {number} current - 当前参与人数
 * @param {number} target  - 目标人数
 */
function GroupProgress({ current, target }) {
  // 控制进度条宽度：初始为 0，挂载后动画到实际值
  const [width, setWidth] = useState(0)
  const percent = Math.min(Math.round((current / target) * 100), 100)

  useEffect(() => {
    // 延迟 300ms 再触发动画，确保 DOM 已渲染，transition 能生效
    const t = setTimeout(() => setWidth(percent), 300)
    return () => clearTimeout(t)
  }, [percent])

  return (
    <div className="group-progress">
      <div className="progress-header">
        <span className="progress-label">
          已有 <em className="progress-count">{current}</em> 人参与拼团
        </span>
        <span className="progress-target">目标 {target} 人</span>
      </div>
      {/* 进度条轨道 */}
      <div className="progress-track">
        <div
          className={`progress-fill ${percent >= 70 ? 'urgent' : ''}`}
          style={{ width: `${width}%`, transition: 'width 1.2s cubic-bezier(0.4, 0, 0.2, 1)' }}
        />
      </div>
      <p className="progress-tip">
        🔥 还差 <strong>{target - current}</strong> 人即可达成目标！
      </p>
    </div>
  )
}

// ── 子组件：单条拼团记录 ──────────────────────────────────────

/**
 * GroupItem - 单条拼团用户记录（含倒计时）
 * @param {object}   group  - { teamId, userId, remainSeconds, remainCount }
 * @param {Function} onJoin - 点击「立即抢单」的回调
 * @param {boolean}  disabled - 是否禁用按钮
 */
function GroupItem({ group, onJoin, disabled }) {
  const [remain, setRemain] = useState(group.remainSeconds)

  useEffect(() => {
    if (remain <= 0) return
    const timer = setInterval(() => {
      setRemain(prev => {
        if (prev <= 1) { clearInterval(timer); return 0 }
        return prev - 1
      })
    }, 1000)
    return () => clearInterval(timer)
  }, [])

  // 获取用户头像（简单处理，可以根据 userId 生成不同的 emoji）
  const getAvatar = (userId) => {
    const avatars = ['👨‍💻', '🧑', '👩', '👨', '👩‍💼', '👨‍🎓']
    const index = userId ? userId.charCodeAt(userId.length - 1) % avatars.length : 0
    return avatars[index]
  }

  return (
    <div className="group-item">
      <div className="group-avatar">{getAvatar(group.userId)}</div>
      <div className="group-info">
        <span className="group-username">{group.userId}</span>
        <span className="group-countdown">
          {remain > 0
            ? <>仅剩{group.remainCount}人，拼单即将结束 <em>{formatTime(remain)}</em></>
            : <span className="group-expired">拼单已结束</span>
          }
        </span>
      </div>
      <button
        className={`btn-join ${remain <= 0 || disabled ? 'disabled' : ''}`}
        onClick={() => remain > 0 && !disabled && onJoin(group)}
        disabled={remain <= 0 || disabled}
      >
        {disabled ? '锁单中...' : '参与拼团'}
      </button>
    </div>
  )
}

// ── 主组件：商品详情页 ────────────────────────────────────────

function ProductPage() {
  const navigate = useNavigate()

  // ── 状态 ──
  const [modalOpen, setModalOpen]       = useState(false)
  const [orderType, setOrderType]       = useState('group')
  const [successMsg, setSuccessMsg]     = useState('')
  const [showConfetti, setShowConfetti] = useState(false)
  // 当前登录用户（从 Cookie 读取）
  const [currentUser, setCurrentUser]   = useState(getCurrentUser())
  // 导航栏用户下拉菜单是否展开
  const [showUserMenu, setShowUserMenu] = useState(false)
  // 用于点击外部关闭下拉菜单
  const menuRef = useRef(null)
  // 选中的拼团（参与拼团时使用）
  const [selectedTeam, setSelectedTeam] = useState(null)
  // 锁单结果
  const [lockResult, setLockResult] = useState(null)
  // 锁单中状态
  const [locking, setLocking] = useState(false)

  // ── 商品数据状态 ──
  const [loading, setLoading] = useState(true)
  const [productData, setProductData] = useState(null)
  const [error, setError] = useState(null)

  // 固定的商品ID和用户ID（可以根据实际情况调整）
  const GOODS_ID = '9890001'
  // 从Cookie中获取用户名（字段名是username）
  const userId = currentUser?.username || 'xfg01'

  /**
   * 加载商品数据
   */
  const loadProductData = async () => {
    try {
      setLoading(true)
      setError(null)
      const data = await queryGroupBuyMarketConfig(userId, GOODS_ID)
      setProductData(data)
    } catch (err) {
      setError(err.message || '加载失败')
      console.error('加载商品数据失败:', err)
    } finally {
      setLoading(false)
    }
  }

  /**
   * 组件挂载时加载数据
   */
  useEffect(() => {
    loadProductData()
  }, [userId])

  /**
   * 点击页面其他区域时关闭用户下拉菜单
   * document.addEventListener 监听全局点击，判断点击是否在菜单外部
   */
  useEffect(() => {
    const handleClickOutside = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) {
        setShowUserMenu(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  /** 退出登录：清除 Cookie，更新状态 */
  const handleLogout = () => {
    logout()
    setCurrentUser(null)
    setShowUserMenu(false)
  }

  /** 检查登录，未登录跳转登录页 */
  const checkLogin = () => {
    if (!isLoggedIn()) {
      navigate('/login', { state: { from: '/' } })
      return false
    }
    return true
  }

  /**
   * 执行锁单操作
   */
  const performLock = async (type, team = null) => {
    setLocking(true)
    try {
      const activityId = team?.activityId || (teamList.length > 0 ? teamList[0].activityId : 100123)
      const outTradeNo = generateOutTradeNo()
      const lockParams = {
        userId: userId,
        source: 's01',
        channel: 'c01',
        goodsId: GOODS_ID,
        activityId: activityId,
        teamId: team?.teamId,
        outTradeNo: outTradeNo,
        notifyUrl: GROUP_BUY_NOTIFY_URL,
      }
      console.log('锁单请求参数:', lockParams)
      const result = await lockMarketPayOrder(lockParams)
      console.log('锁单结果:', result)
      // 将 outTradeNo 添加到 lockResult 中，因为后端返回的结果不包含这个字段
      setLockResult({ ...result, outTradeNo: outTradeNo })
      setSelectedTeam(team)
      setOrderType(type)
      setModalOpen(true)
    } catch (err) {
      console.error('锁单失败:', err)
      alert('锁单失败: ' + (err.message || '请重试'))
    } finally {
      setLocking(false)
    }
  }

  const handleJoinGroup = (team) => {
    if (checkLogin()) {
      performLock('join', team)
    }
  }
  const handleSingleBuy = () => {
    if (checkLogin()) {
      performLock('single', null)
    }
  }
  const handleGroupBuy  = () => {
    if (checkLogin()) {
      performLock('group', null)
    }
  }

  /** 支付完成：关闭弹窗，触发彩带，显示提示 */
  const handlePayConfirm = () => {
    setModalOpen(false)
    setShowConfetti(true)   // 触发彩带动画
    const typeText = orderType === 'single' ? '单独购买' : '拼团购买'
    setSuccessMsg(`🎉 ${typeText}成功！感谢您的购买`)
    setTimeout(() => setSuccessMsg(''), 4000)
    // 重新加载数据
    loadProductData()
  }

  // 从后端数据中提取信息
  const goods = productData?.goods || {}
  const teamList = productData?.teamList || []
  const teamStatistic = productData?.teamStatistic || {}

  // 转换拼团列表数据
  const groupList = teamList.map(team => ({
    teamId: team.teamId,
    userId: team.userId,
    remainSeconds: parseTimeToSeconds(team.validTimeCountdown),
    remainCount: team.targetCount - team.lockCount,
    activityId: team.activityId,
  }))

  const payAmount = orderType === 'single' ? goods.originalPrice : goods.payPrice

  // 加载中状态
  if (loading) {
    return (
      <div className="product-page">
        <div className="loading-container">
          <div className="loading-spinner"></div>
          <p>加载中...</p>
        </div>
      </div>
    )
  }

  // 错误状态
  if (error) {
    return (
      <div className="product-page">
        <div className="error-container">
          <p className="error-message">❌ {error}</p>
          <button className="btn-retry" onClick={loadProductData}>重试</button>
        </div>
      </div>
    )
  }

  return (
    <div className="product-page">

      {/* ===== 1. 顶部导航栏 ===== */}
      <div className="nav-bar">
        <span className="nav-title">商品详情</span>

        {/* 右侧：已登录显示用户名+下拉菜单，未登录显示登录按钮 */}
        {currentUser ? (
          <div className="nav-user-wrap" ref={menuRef}>
            {/* 点击展开/收起下拉菜单 */}
            <button
              className="nav-user-btn"
              onClick={() => setShowUserMenu(v => !v)}
            >
              👤 {currentUser.username} <span className="nav-arrow">{showUserMenu ? '▲' : '▼'}</span>
            </button>
            {/* 下拉菜单：我的订单、退出登录 */}
            {showUserMenu && (
              <div className="nav-dropdown">
                <button className="nav-dropdown-item" onClick={() => { setShowUserMenu(false); navigate('/orders'); }}>
                  📦 我的订单
                </button>
                <button className="nav-dropdown-item logout" onClick={handleLogout}>
                  🚪 退出登录
                </button>
              </div>
            )}
          </div>
        ) : (
          <button className="nav-login-btn" onClick={() => navigate('/login')}>
            登录
          </button>
        )}
      </div>

      {/* ===== 2. 轮播图 ===== */}
      <Carousel images={PRODUCT_IMAGES} interval={3000} />

      {/* ===== 3. 商品信息区 ===== */}
      <div className="product-info">
        <h1 className="product-name">手写MyBatis：渐进式源码实践（全彩）</h1>
      </div>

      {/* ===== 4. 促销横幅 ===== */}
      <div className="promo-banner">
        <span className="promo-icon">🔥</span>
        <span className="promo-text">
          大促优惠！直降¥{goods.deductionPrice || 0}，{teamStatistic.allTeamUserCount || 0}人再抢，参与马上抢到
        </span>
      </div>

      {/* ===== 5. 拼团进度条 ===== */}
      <GroupProgress
        current={teamStatistic.allTeamUserCount || 0}
        target={100}
      />

      {/* ===== 6. 拼团列表 ===== */}
      <div className="group-list">
        {groupList.length > 0 ? (
          groupList.map(group => (
            <GroupItem key={group.teamId} group={group} onJoin={handleJoinGroup} disabled={locking} />
          ))
        ) : (
          <div className="empty-group-tip">
            <p className="empty-icon">🎉</p>
            <p className="empty-text">小伙伴，赶紧去开团吧，做村里最靓的仔。</p>
          </div>
        )}
      </div>

      {/* ===== 7. 支付成功提示 ===== */}
      {successMsg && <div className="success-toast">{successMsg}</div>}

      {/* ===== 8. 底部价格栏（固定底部） ===== */}
      <div className="price-bar">
        <div className="price-info">
          <span className="price-current">¥{goods.payPrice || 0}</span>
          <span className="price-original">¥{goods.originalPrice || 0}</span>
        </div>
        <div className="price-actions">
          <button className="btn-single" onClick={handleSingleBuy} disabled={locking}>
            {locking ? '锁单中...' : '单独购买'}
          </button>
          {/* btn-group 有脉冲光晕动画，吸引用户点击 */}
          <button className="btn-group pulse" onClick={handleGroupBuy} disabled={locking}>
            {locking ? '锁单中...' : '开团购买'}
          </button>
        </div>
      </div>

      {/* ===== 9. 实时购买通知浮窗 ===== */}
      <PurchaseTicker />

      {/* ===== 10. 支付弹窗 ===== */}
      <PaymentModal
        isOpen={modalOpen}
        amount={payAmount}
        qrCodeSrc="/images/sku-13811216-04.png"
        orderType={orderType}
        lockResult={lockResult}
        orderInfo={{
          userId: userId,
          goodsId: GOODS_ID,
          activityId: selectedTeam?.activityId || (teamList.length > 0 ? teamList[0].activityId : 100123),
          source: 's01',
          channel: 'c01',
          teamId: selectedTeam?.teamId,
        }}
        onClose={() => setModalOpen(false)}
        onConfirm={handlePayConfirm}
      />

      {/* ===== 11. 彩带庆祝动画（支付成功后触发） ===== */}
      <Confetti active={showConfetti} onDone={() => setShowConfetti(false)} />

    </div>
  )
}

export default ProductPage
