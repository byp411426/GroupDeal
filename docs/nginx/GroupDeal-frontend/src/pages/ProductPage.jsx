import React, { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Button, Popup, Toast } from '@nutui/nutui-react'
import { Share, Star } from '@nutui/icons-react'
import Carousel from '../components/Carousel.jsx'
import PaymentModal from '../components/PaymentModal.jsx'
import Confetti from '../components/Confetti.jsx'
import PageHeader from '../components/PageHeader.jsx'
import { isLoggedIn, getCurrentUser } from '../utils/auth.js'
import { queryGroupBuyMarketConfig } from '../api/product.js'
import { fetchGoodsDetail } from '../api/goods.js'
import { queryFriendList } from '../api/social.js'
import { queryAvailableCoupons } from '../api/marketing.js'
import { MALL_API_BASE_URL } from '../config/env.js'
import {
  closePaymentWindow,
  extractOutTradeNo,
  openPaymentWindow,
  writePayForm,
} from '../components/paymentWindow.js'
import './ProductPage.css'

// ── Mock 数据生成 ────────────────────────────────────────────────────

const MOCK_USERS = ['拼团达人', '省钱小能手', '薅羊毛专家', '快乐购物', '小米粉丝',
  '精打细算', '团购狂人', '优惠猎人', '剁手党', '品质生活',
  '爱购物', '天天拼', '好价达人', '羊毛党', '购物车', '拼着买',
  'lucky**', 'happy**', 'shop**', 'buyer**']

const REVIEW_TEXTS = [
  '收到了，质量很好，跟描述一致，物流也很快！',
  '拼团买的，价格很划算，正品无疑，推荐购买！',
  '包装精美，发货速度快，用了几天来追评，体验很好。',
  '性价比超高，和朋友一起拼的，比单买省了不少。',
  '第二次买了，一如既往的好，老客户了！',
  '东西收到了，质量不错，拼团价格给力，五星好评。',
  '发货快，包装好，正品行货，值得信赖！',
  '帮朋友拼的，他说很好用，下次还来。',
  '物流超快，第二天就到了，东西也很好，满意！',
  '质量超出预期，拼团价太香了，已经推荐给同事了。',
]

function maskName(name) {
  if (name.length <= 2) return name[0] + '*'
  return name[0] + '*'.repeat(name.length - 2) + name[name.length - 1]
}


function randomMockReviews(count) {
  const reviews = []
  for (let i = 0; i < count; i++) {
    const userName = MOCK_USERS[Math.floor(Math.random() * MOCK_USERS.length)]
    const text = REVIEW_TEXTS[Math.floor(Math.random() * REVIEW_TEXTS.length)]
    const daysAgo = Math.floor(Math.random() * 30) + 1
    const date = new Date(Date.now() - daysAgo * 86400000)
    const stars = Math.random() > 0.2 ? 5 : 4
    const specs = ['标准版', '升级版', '套装版', '基础版']
    reviews.push({
      id: i,
      userName: maskName(userName),
      avatar: userName[0],
      stars,
      text,
      date: `${date.getMonth() + 1}月${date.getDate()}日`,
      spec: specs[Math.floor(Math.random() * specs.length)],
    })
  }
  return reviews
}

function formatCountdown(endTime) {
  const diff = new Date(endTime).getTime() - Date.now()
  if (diff <= 0) return '已结束'
  const h = Math.floor(diff / 3600000)
  const m = Math.floor((diff % 3600000) / 60000)
  const s = Math.floor((diff % 60000) / 1000)
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}

// ── 组件 ────────────────────────────────────────────────────────────

function MockGroupCard({ team, onJoin, disabled }) {
  const [countdown, setCountdown] = useState(formatCountdown(team.validEndTime))

  useEffect(() => {
    const timer = setInterval(() => {
      setCountdown(formatCountdown(team.validEndTime))
    }, 1000)
    return () => clearInterval(timer)
  }, [team.validEndTime])

  const expired = countdown === '已结束'

  return (
    <div className="group-item">
      <div className="group-avatar">{team.userId.slice(0, 1)}</div>
      <div className="group-info">
        <div className="group-user">{team.userId}</div>
        <div className="group-countdown">
          还差 <strong>{team.remainCount}</strong> 人成团 · 剩余 {countdown}
        </div>
      </div>
      <button
        className={`btn-join ${expired ? 'disabled' : ''}`}
        onClick={() => !expired && onJoin(team)}
        disabled={disabled || expired}
      >
        {expired ? '已结束' : '去参团'}
      </button>
    </div>
  )
}

function ReviewItem({ review }) {
  return (
    <div className="review-item">
      <div className="review-header">
        <div className="review-avatar">{review.avatar}</div>
        <span className="review-user">{review.userName}</span>
        <span className="review-stars">
          {[1, 2, 3, 4, 5].map(i => (
            <Star key={i} width={12} height={12} color={i <= review.stars ? '#ff9500' : '#ddd'} />
          ))}
        </span>
        <span className="review-date">{review.date}</span>
      </div>
      <p className="review-text">{review.text}</p>
      <span className="review-spec">已购：{review.spec}</span>
    </div>
  )
}

// ── 主组件 ──────────────────────────────────────────────────────────

function ProductPage() {
  const navigate = useNavigate()
  const { goodsId = '10001' } = useParams()
  const spuId = parseInt(goodsId)

  const [modalOpen, setModalOpen] = useState(false)
  const [orderType, setOrderType] = useState('group')
  const [selectedTeam, setSelectedTeam] = useState(null)
  const [lockResult, setLockResult] = useState(null)
  const [locking, setLocking] = useState(false)
  // 支付新窗口引用：支付确认后自动关闭，避免遗留"第二个页面"
  const payWindowRef = useRef(null)
  const [showConfetti, setShowConfetti] = useState(false)
  const [successMsg, setSuccessMsg] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [productData, setProductData] = useState(null)
  const [goodsDetail, setGoodsDetail] = useState(null)
  const [inviteVisible, setInviteVisible] = useState(false)
  const [friends, setFriends] = useState([])
  const [friendsLoading, setFriendsLoading] = useState(false)
  // 确认订单 / 选券
  const [checkoutVisible, setCheckoutVisible] = useState(false)
  const [checkoutType, setCheckoutType] = useState('group') // group | single | join
  const [checkoutTeam, setCheckoutTeam] = useState(null)
  const [selectedCouponId, setSelectedCouponId] = useState(undefined)
  const [availableCoupons, setAvailableCoupons] = useState([])
  const [unavailableCoupons, setUnavailableCoupons] = useState([])
  const [couponLoading, setCouponLoading] = useState(false)

  // Mock 拼团列表和评价（基于spuId生成稳定数据）
  const mockReviews = useMemo(() => randomMockReviews(5 + (spuId % 5)), [spuId])
  const reviewCount = useMemo(() => 1200 + (spuId % 9000), [spuId])

  const currentUser = getCurrentUser()
  const userId = currentUser?.username || 'xfg01'

  const goods = productData?.goods || {}
  const teamList = productData?.teamList || []
  const teamStatistic = productData?.teamStatistic || {}

  const detail = goodsDetail || {}
  const defaultSku = detail.defaultSku || {}
  const skuList = detail.skuList || []
  // 只使用本地相对路径，避免外链（Amazon 等）加载失败
  const detailImages = (detail.images || []).filter((url) => typeof url === 'string' && url.startsWith('/'))
  const legacyGoodsId = defaultSku.skuCode || String(spuId)

  // 只用真实队伍（从API返回），按teamId去重
  const displayTeams = useMemo(() => {
    const seen = new Set()
    return teamList
      .filter(team => team.userId !== userId)
      .filter(team => {
        if (seen.has(team.teamId)) return false
        seen.add(team.teamId)
        return true
      })
      .map(team => ({
        ...team,
        remainCount: Math.max((team.targetCount || 0) - (team.lockCount || 0), 0),
        isReal: true,
      }))
      .slice(0, 5)
  }, [teamList, userId])

  const loadProductData = async () => {
    try {
      setLoading(true)
      setError('')
      const detailData = await fetchGoodsDetail(spuId)
      setGoodsDetail(detailData)
      if (!detailData) {
        setError('商品不存在')
        setLoading(false)
        return
      }
      const bridgeGoodsId = detailData.defaultSku?.skuCode || String(spuId)
      try {
        const data = await queryGroupBuyMarketConfig(userId, bridgeGoodsId)
        setProductData(data)
      } catch (e) {
        // 拼团配置加载失败不影响页面展示
        console.warn('拼团配置加载失败，使用mock数据')
        setProductData(null)
      }
    } catch (err) {
      setError(err.message || '加载商品失败')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadProductData()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [userId, spuId])

  const checkLogin = () => {
    if (!isLoggedIn()) {
      navigate('/login', { state: { from: `/product/${goodsId}` } })
      return false
    }
    return true
  }

  const getCheckoutBasePrice = (type, team = checkoutTeam) => {
    const gp = goods.payPrice || defaultSku.groupPrice || 0
    const op = goods.originalPrice || defaultSku.originalPrice || 0
    if (type === 'single') return op || gp
    if (type === 'join' && team?.payPrice != null) return team.payPrice
    return gp
  }

  const selectedCouponItem = useMemo(
    () => availableCoupons.find((c) => c.couponId === selectedCouponId),
    [availableCoupons, selectedCouponId]
  )
  const checkoutBasePrice = getCheckoutBasePrice(checkoutType)
  const couponDiscount = selectedCouponItem?.couponDiscountPrice ?? 0
  const finalPayPrice = selectedCouponItem?.estimatedPayPrice ?? checkoutBasePrice

  const loadCheckoutCoupons = async (type, team = checkoutTeam) => {
    setCouponLoading(true)
    setAvailableCoupons([])
    setUnavailableCoupons([])
    setSelectedCouponId(undefined)
    try {
      const amount = getCheckoutBasePrice(type, team)
      const result = await queryAvailableCoupons({
        userId,
        goodsId: legacyGoodsId,
        amount,
        source: 's01',
        channel: 'c01',
      })
      setAvailableCoupons(result?.availableList || [])
      setUnavailableCoupons(result?.unavailableList || [])
    } catch (e) {
      console.warn('优惠券加载失败', e)
      Toast.show({ content: '优惠券加载失败，可先不使用优惠券' })
    } finally {
      setCouponLoading(false)
    }
  }

  /** 开团/参团/直购：先打开选券确认层，再支付 */
  const openCheckout = (type, team = null) => {
    if (!checkLogin()) return
    setCheckoutType(type)
    setCheckoutTeam(team)
    setSelectedCouponId(undefined)
    setCheckoutVisible(true)
    void loadCheckoutCoupons(type, team)
  }

  const performLock = async () => {
    if (!checkLogin()) return
    let payWindow = null
    setLocking(true)
    try {
      // 必须在点击事件的同步阶段打开窗口，否则等待接口后再打开会被浏览器拦截。
      payWindow = openPaymentWindow(() => window.open('', '_blank'))
      payWindowRef.current = payWindow

      const team = checkoutTeam
      const type = checkoutType
      const payParams = {
        userId,
        productId: legacyGoodsId,
        goodsId: legacyGoodsId,
        activityId: team?.activityId || goods.activityId || '1001001',
        teamId: team?.isReal ? team.teamId : undefined,
        couponId: selectedCouponId || undefined,
        source: 's01',
        channel: 'c01',
      }

      let res
      try {
        res = await fetch(`${MALL_API_BASE_URL}/api/v1/alipay/create_pay_order`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payParams),
        })
      } catch (networkErr) {
        throw new Error('支付服务连不上（8080）。请确认 s-pay-mall 与 GroupDeal 都在运行')
      }

      const raw = await res.text()
      if (!raw) {
        throw new Error(`支付服务无响应（HTTP ${res.status}）。请确认商城 8080 已启动`)
      }
      let result
      try {
        result = JSON.parse(raw)
      } catch (parseErr) {
        throw new Error(`支付服务返回异常（HTTP ${res.status}）`)
      }
      if (result.code !== '0000') {
        throw new Error(result.info || '创建支付单失败')
      }

      const payUrl = result.data
      const outTradeNo = extractOutTradeNo(payUrl, `${Date.now()}`)
      writePayForm(payWindow, payUrl)
      setCheckoutVisible(false)
      setLockResult({
        orderId: outTradeNo,
        payUrl,
        outTradeNo,
        teamId: team?.teamId,
        payAmount: finalPayPrice,
        couponId: selectedCouponId,
      })
      setSelectedTeam(team)
      setOrderType(type)
      setModalOpen(true)
    } catch (err) {
      closePaymentWindow(payWindow)
      payWindowRef.current = null
      Toast.show({ content: err.message || '锁单失败，请重试' })
    } finally {
      setLocking(false)
    }
  }

  // 关闭支付新窗口（若还开着）
  const closePayWindow = () => {
    closePaymentWindow(payWindowRef.current)
    payWindowRef.current = null
  }

  const handlePayConfirm = () => {
    closePayWindow()
    setModalOpen(false)
    setShowConfetti(true)
    setSuccessMsg('支付成功，订单已进入拼团流程')
    window.setTimeout(() => setSuccessMsg(''), 3200)
    loadProductData()
  }

  const openInvite = async () => {
    if (!checkLogin()) return
    setInviteVisible(true)
    setFriendsLoading(true)
    try {
      const data = await queryFriendList(userId)
      setFriends(data || [])
    } catch (e) {
      setFriends([])
    } finally {
      setFriendsLoading(false)
    }
  }

  const buildInviteText = () => {
    return `【乐拼商城】${userId} 邀请你一起拼《${detail.goodsName || goods.goodsName}》，拼团价 ¥${goods.payPrice || defaultSku.groupPrice || 0}，快来参团！`
  }

  const copyInvite = async (friendUserId) => {
    const text = buildInviteText()
    try {
      await navigator.clipboard.writeText(text)
      Toast.show({ content: friendUserId ? `邀请文案已复制` : '邀请文案已复制' })
    } catch (e) {
      Toast.show({ content: '复制失败，请手动复制' })
    }
  }

  if (loading) {
    return (
      <div className="sub-page">
        <PageHeader title="商品详情" />
        <div className="loading-box">加载中...</div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="sub-page">
        <PageHeader title="商品详情" />
        <div className="loading-box">
          <p>{error}</p>
          <button className="ghost-btn" onClick={loadProductData}>重试</button>
        </div>
      </div>
    )
  }

  // 计算价格
  const activeTeamPrice = displayTeams
    .map(team => Number(team.payPrice))
    .filter(price => Number.isFinite(price) && price > 0)
    .sort((a, b) => a - b)[0]
  const groupPrice = activeTeamPrice || goods.payPrice || defaultSku.groupPrice || 0
  const originalPrice = goods.originalPrice || defaultSku.originalPrice || 0
  const savedAmount = originalPrice > groupPrice ? (originalPrice - groupPrice).toFixed(2) : 0

  return (
    <div className="product-page sub-page">
      <PageHeader
        title="商品详情"
        right={(
          <button className="invite-entry" onClick={openInvite}>
            <Share width={16} height={16} /> 邀请助力
          </button>
        )}
      />

      {/* 商品图片轮播 */}
      <Carousel
        images={detailImages.length > 0 ? detailImages.map((url, i) => ({ src: url, alt: `商品图${i + 1}` })) : [{ src: detail.mainImage || '', alt: '商品主图' }]}
        interval={3200}
      />

      {/* 价格区 */}
      <section className="price-section">
        <div className="price-main">
          <span className="price-symbol">¥</span>
          <span className="price-amount">{groupPrice}</span>
          {originalPrice > 0 && originalPrice > groupPrice && (
            <span className="price-original">¥{originalPrice}</span>
          )}
          {savedAmount > 0 && (
            <span className="price-save">省¥{savedAmount}</span>
          )}
        </div>
        <div className="price-tags">
          <span className="tag-group">拼团价</span>
          {detail.brandName && <span className="tag-brand">{detail.brandName}</span>}
        </div>
        <div className="price-sales">
          <span>已拼{reviewCount}+件</span>
          <span>好评率98%</span>
        </div>
      </section>

      {/* 商品标题区 */}
      <section className="goods-title-section">
        <h1 className="goods-title-text">{detail.goodsName || goods.goodsName}</h1>
        {detail.subTitle && <p className="goods-sub-text">{detail.subTitle}</p>}
        <div className="goods-meta-tags">
          {detail.shopName && <span className="meta-tag">📦 {detail.shopName}</span>}
          {detail.categoryName && <span className="meta-tag">🏷️ {detail.categoryName}</span>}
          <span className="meta-tag">🚚 48小时发货</span>
          <span className="meta-tag">🔄 7天无理由退货</span>
        </div>
      </section>

      {/* 拼团信息区 */}
      <section className="group-section">
        <div className="group-section-header">
          <h2>🔥 正在拼团</h2>
          {displayTeams.length > 0 && <span className="group-count">{displayTeams.length}个团进行中</span>}
        </div>
        {displayTeams.length > 0 ? (
          <div className="group-list">
            {displayTeams.map(team => (
              <MockGroupCard
                key={team.teamId}
                team={team}
                onJoin={(item) => openCheckout('join', item)}
                disabled={locking}
              />
            ))}
          </div>
        ) : (
          <div className="group-empty">暂无进行中的拼团，点击"开团买"发起新团</div>
        )}
        <div className="group-hint" onClick={openInvite}>
          💡 邀请好友拼团，成团更快享更低价格 →
        </div>
      </section>

      {/* 商品评价区 */}
      <section className="review-section">
        <div className="review-header-bar">
          <h2>商品评价（{reviewCount}）</h2>
          <span className="review-rate">
            <Star width={14} height={14} color="#ff9500" /> 4.8分
          </span>
        </div>
        <div className="review-list">
          {mockReviews.map(review => (
            <ReviewItem key={review.id} review={review} />
          ))}
        </div>
      </section>

      {/* 商品详情区 */}
      <section className="goods-detail-section">
        <h2>商品详情</h2>
        <div className="detail-params">
          {detail.brandName && (
            <div className="param-row">
              <span className="param-label">品牌</span>
              <span className="param-value">{detail.brandName}</span>
            </div>
          )}
          {detail.merchantName && (
            <div className="param-row">
              <span className="param-label">商家</span>
              <span className="param-value">{detail.merchantName}</span>
            </div>
          )}
          {detail.categoryName && (
            <div className="param-row">
              <span className="param-label">分类</span>
              <span className="param-value">{detail.categoryName}</span>
            </div>
          )}
          {detail.shopName && (
            <div className="param-row">
              <span className="param-label">店铺</span>
              <span className="param-value">{detail.shopName}</span>
            </div>
          )}
        </div>
        {detail.description && (
          <div className="goods-desc-block">
            <h3>商品介绍</h3>
            <p>{detail.description}</p>
          </div>
        )}
        {skuList.length > 0 && (
          <div className="sku-list-block">
            <h3>规格选择（{skuList.length}种）</h3>
            {skuList.map(sku => (
              <div key={sku.skuId} className="sku-item">
                <span className="sku-name">{sku.skuName}</span>
                <span className="sku-price">拼团¥{groupPrice}</span>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* 服务保障 */}
      <section className="service-section">
        <h2>服务保障</h2>
        <div className="service-items">
          <div className="service-item">✅ 正品保障</div>
          <div className="service-item">📦 包邮</div>
          <div className="service-item">🔄 7天退换</div>
          <div className="service-item">⚡ 极速发货</div>
          <div className="service-item">🛡️ 假一赔十</div>
        </div>
      </section>

      {successMsg && <div className="success-toast">{successMsg}</div>}

      {/* 底部价格栏 */}
      <footer className="price-bar">
        <div className="price-info">
          <span className="price-current">¥{groupPrice}</span>
          {originalPrice > 0 && originalPrice > groupPrice && (
            <span className="price-original">¥{originalPrice}</span>
          )}
        </div>
        <div className="price-actions">
          <button className="btn-single" onClick={() => openCheckout('single')} disabled={locking}>
            ¥{originalPrice || groupPrice} 单独买
          </button>
          <button className="btn-group" onClick={() => openCheckout('group')} disabled={locking}>
            ¥{groupPrice} 开团买
          </button>
        </div>
      </footer>

      {/* 邀请好友弹窗 */}
      <Popup
        visible={inviteVisible}
        position="bottom"
        round
        closeable
        onClose={() => setInviteVisible(false)}
        title="邀请好友助力"
      >
        <div className="invite-panel">
          <p className="invite-tip">把拼团链接发给好友，成团更快、还能冲击邀请榜</p>
          <Button block type="primary" onClick={() => copyInvite(null)}>一键复制邀请文案</Button>
          <div className="invite-friends">
            {friendsLoading ? (
              <p className="invite-loading">好友加载中...</p>
            ) : friends.length === 0 ? (
              <p className="invite-empty">还没有好友，先去添加好友吧</p>
            ) : (
              friends.map(friend => (
                <div key={friend.friendUserId} className="invite-friend-item">
                  <div className="invite-friend-avatar">
                    {friend.friendUserId?.slice(0, 1)?.toUpperCase()}
                  </div>
                  <span className="invite-friend-name">{friend.nickname || friend.friendUserId}</span>
                  <Button size="small" onClick={() => copyInvite(friend.friendUserId)}>喊TA来拼</Button>
                </div>
              ))
            )}
          </div>
        </div>
      </Popup>

      {/* 确认订单 / 选择优惠券 */}
      <Popup
        visible={checkoutVisible}
        position="bottom"
        round
        closeable
        onClose={() => !locking && setCheckoutVisible(false)}
        title="确认订单"
      >
        <div className="checkout-panel">
          <div className="checkout-mode">
            {checkoutType === 'single'
              ? '原价购买，支付成功后发货'
              : checkoutType === 'join'
                ? `加入拼团${checkoutTeam ? `，还差 ${Math.max((checkoutTeam.targetCount || 0) - (checkoutTeam.lockCount || 0), 0)} 人成团` : ''}`
                : '发起拼团，成团后发货'}
          </div>

          <div className="checkout-price-rows">
            <div className="checkout-row">
              <span>商品价格</span>
              <span>¥{Number(checkoutBasePrice).toFixed(2)}</span>
            </div>
            <div className="checkout-row">
              <span>优惠券抵扣</span>
              <span className="checkout-discount">-¥{Number(couponDiscount).toFixed(2)}</span>
            </div>
            <div className="checkout-row checkout-row-final">
              <span>最终应付</span>
              <strong>¥{Number(finalPayPrice).toFixed(2)}</strong>
            </div>
          </div>

          <div className="checkout-coupon-title">
            选择优惠券
            {(availableCoupons.length + unavailableCoupons.length) > 0
              ? `（可用 ${availableCoupons.length} / 不可用 ${unavailableCoupons.length}）`
              : ''}
          </div>

          {couponLoading ? (
            <div className="checkout-coupon-loading">优惠券加载中...</div>
          ) : (
            <div className="checkout-coupon-list">
              <label className={`checkout-coupon-item ${!selectedCouponId ? 'active' : ''}`}>
                <input
                  type="radio"
                  name="checkout-coupon"
                  checked={!selectedCouponId}
                  onChange={() => setSelectedCouponId(undefined)}
                />
                <div>
                  <div className="checkout-coupon-name">不使用优惠券</div>
                  <div className="checkout-coupon-desc">按原价/拼团价支付</div>
                </div>
              </label>

              {availableCoupons.map((coupon) => (
                <label
                  key={coupon.couponId}
                  className={`checkout-coupon-item ${selectedCouponId === coupon.couponId ? 'active' : ''}`}
                >
                  <input
                    type="radio"
                    name="checkout-coupon"
                    checked={selectedCouponId === coupon.couponId}
                    onChange={() => setSelectedCouponId(coupon.couponId)}
                  />
                  <div>
                    <div className="checkout-coupon-name">{coupon.couponName}</div>
                    <div className="checkout-coupon-desc">
                      {coupon.discountDesc}
                      {coupon.estimatedPayPrice != null
                        ? ` · 预计实付 ¥${Number(coupon.estimatedPayPrice).toFixed(2)}`
                        : ''}
                    </div>
                  </div>
                </label>
              ))}

              {unavailableCoupons.length > 0 && (
                <>
                  <div className="checkout-coupon-sub">不可用优惠券</div>
                  {unavailableCoupons.map((coupon) => (
                    <div key={coupon.couponId} className="checkout-coupon-item disabled">
                      <div>
                        <div className="checkout-coupon-name">{coupon.couponName}</div>
                        <div className="checkout-coupon-desc">{coupon.reason || coupon.discountDesc}</div>
                      </div>
                    </div>
                  ))}
                </>
              )}

              {availableCoupons.length === 0 && unavailableCoupons.length === 0 && (
                <div className="checkout-coupon-empty">暂无可用优惠券</div>
              )}
            </div>
          )}

          <Button
            block
            type="primary"
            loading={locking}
            disabled={locking || couponLoading}
            onClick={() => void performLock()}
          >
            去支付 ¥{Number(finalPayPrice).toFixed(2)}
          </Button>
        </div>
      </Popup>

      <PaymentModal
        isOpen={modalOpen}
        amount={lockResult?.payAmount ?? (orderType === 'single' ? originalPrice : groupPrice)}
        orderType={orderType}
        lockResult={lockResult}
        orderInfo={{
          userId,
          goodsId: legacyGoodsId,
          activityId: selectedTeam?.activityId || goods.activityId || '1001001',
          source: 's01',
          channel: 'c01',
          teamId: selectedTeam?.teamId,
        }}
        onClose={() => setModalOpen(false)}
        onConfirm={handlePayConfirm}
      />

      <Confetti active={showConfetti} onDone={() => setShowConfetti(false)} />
    </div>
  )
}

export default ProductPage
