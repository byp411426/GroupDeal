import React, { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Dialog, Toast } from '@nutui/nutui-react'

import PageHeader from '../components/PageHeader.jsx'
import { checkIn, drawLottery, queryMarketingOverview } from '../api/marketing.js'
import { getCurrentUser, isLoggedIn } from '../utils/auth.js'
import './PointsPage.css'

const WHEEL_SEGMENTS = [
  { key: '10积分', label: '10积分' },
  { key: '95折券', label: '95折券' },
  { key: '满50减5元券', label: '满50减5' },
  { key: '立减5元券', label: '立减5元' },
  { key: '100元内免单券', label: '免单券' },
  { key: '满100减10元券', label: '满100减10' },
]

const COUPONS_PER_PAGE = 6

function PointsPage() {
  const navigate = useNavigate()
  const currentUser = getCurrentUser()
  const userId = currentUser?.username

  const [loading, setLoading] = useState(true)
  const [overview, setOverview] = useState(null)
  const [drawing, setDrawing] = useState(false)
  const [signing, setSigning] = useState(false)
  const [signedToday, setSignedToday] = useState(false)
  const [wheelDeg, setWheelDeg] = useState(0)
  const [drawResult, setDrawResult] = useState(null)
  const [couponPage, setCouponPage] = useState(1)

  const segmentAngle = useMemo(() => 360 / WHEEL_SEGMENTS.length, [])
  const couponList = overview?.couponList || []
  const totalCouponPages = Math.max(1, Math.ceil(couponList.length / COUPONS_PER_PAGE))
  const pagedCoupons = useMemo(() => {
    const start = (couponPage - 1) * COUPONS_PER_PAGE
    return couponList.slice(start, start + COUPONS_PER_PAGE)
  }, [couponList, couponPage])

  const loadOverview = async () => {
    if (!userId) return
    setLoading(true)
    try {
      const data = await queryMarketingOverview(userId)
      setOverview(data)
    } catch (error) {
      Toast.show({ content: error.message || '积分信息加载失败' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (couponPage > totalCouponPages) {
      setCouponPage(totalCouponPages)
    }
  }, [couponPage, totalCouponPages])

  useEffect(() => {
    if (!isLoggedIn()) {
      navigate('/login', { state: { from: '/points' } })
      return
    }
    loadOverview()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [userId])

  const handleCheckIn = async () => {
    if (!userId) return
    setSigning(true)
    try {
      const data = await checkIn(userId)
      if (data.gainedPoints > 0) {
        Toast.show({ content: `签到成功，+${data.gainedPoints} 积分` })
        setSignedToday(true)
      } else {
        Toast.show({ content: '今日已签到，明天再来吧' })
        setSignedToday(true)
      }
      await loadOverview()
    } catch (error) {
      Toast.show({ content: error.message || '签到失败' })
    } finally {
      setSigning(false)
    }
  }

  const resolvePrizeIndex = (rewardName = '') => {
    const index = WHEEL_SEGMENTS.findIndex(item => rewardName.includes(item.key))
    return index >= 0 ? index : 0
  }

  const handleDraw = async () => {
    if (!userId || drawing || loading) return
    setDrawing(true)
    try {
      const data = await drawLottery(userId)
      const rewardName = data?.primaryReward?.rewardName || ''
      const targetIndex = resolvePrizeIndex(rewardName)
      const targetDeg = 360 - (targetIndex * segmentAngle + segmentAngle / 2)
      const currentDeg = ((wheelDeg % 360) + 360) % 360
      let delta = targetDeg - currentDeg
      if (delta < 0) delta += 360
      const finalDeg = wheelDeg + 6 * 360 + delta
      setWheelDeg(finalDeg)
      window.setTimeout(async () => {
        setDrawResult(data)
        setCouponPage(1)
        setDrawing(false)
        await loadOverview()
      }, 4200)
    } catch (error) {
      setDrawing(false)
      Toast.show({ content: error.message || '抽奖失败' })
    }
  }

  const buildCouponData = (coupon) => {
    const reduce = Number(coupon.reduceAmount || 0)
    const rate = Number(coupon.discountRate || 0)
    const threshold = Number(coupon.thresholdAmount || 0)
    const timeRange = `有效期至 ${String(coupon.validEndTime || '').replace('T', ' ').slice(0, 16)}`
    if (reduce > 0) {
      return {
        price: String(reduce),
        currency: '¥',
        mainTitle: coupon.couponName,
        subTitle: threshold > 0 ? `满${threshold}元可用` : '无门槛立减',
        timeRange,
      }
    }
    if (rate > 0 && rate < 1) {
      return {
        price: (rate * 10).toFixed(1),
        currency: '折',
        mainTitle: coupon.couponName,
        subTitle: coupon.discountDesc || '折扣优惠',
        timeRange,
      }
    }
    return {
      price: '礼',
      currency: '',
      mainTitle: coupon.couponName,
      subTitle: coupon.discountDesc || coupon.scopeDesc || '可在下单时使用',
      timeRange,
    }
  }

  return (
    <div className="points-page sub-page page-narrow">
      <PageHeader title="积分中心" />

      {loading ? (
        <div className="points-loading">正在加载积分信息...</div>
      ) : (
        <>
          <section className="points-overview">
            <div className="points-card">
              <span>当前积分</span>
              <strong>{overview?.availablePoints || 0}</strong>
            </div>
            <div className="points-card">
              <span>累计抽奖</span>
              <strong>{overview?.totalDrawCount || 0}</strong>
            </div>
            <div className="points-card">
              <span>可用优惠券</span>
              <strong>{overview?.availableCouponCount || 0}</strong>
            </div>
          </section>

          <section className="points-actions">
            <Button
              type="primary"
              loading={signing}
              disabled={signedToday}
              onClick={handleCheckIn}
            >
              {signedToday ? '今日已签到' : '签到得积分'}
            </Button>
            <p>每次抽奖消耗 {overview?.drawCostPoints || 20} 积分</p>
          </section>

          <section className="wheel-panel">
            <div className="wheel-pointer">▲</div>
            <div className="wheel-wrap">
              <div
                className="wheel-disc"
                style={{ transform: `rotate(${wheelDeg}deg)` }}
              >
                {WHEEL_SEGMENTS.map((item, index) => {
                  const rotateDeg = index * segmentAngle + segmentAngle / 2
                  return (
                    <span
                      key={item.key}
                      className="wheel-label"
                      style={{ transform: `rotate(${rotateDeg}deg) translateY(-100px)` }}
                    >
                      {item.label}
                    </span>
                  )
                })}
              </div>
              <button className="draw-btn" onClick={handleDraw} disabled={drawing}>
                {drawing ? '抽奖中' : '点击抽奖'}
              </button>
            </div>
          </section>

          <section className="points-next">
            <p>
              距离解锁「{overview?.nextMilestoneReward || '-'}」还差 {overview?.nextMilestoneGap || 0} 次抽奖
            </p>
          </section>

          <section className="coupon-panel">
            <div className="coupon-panel-header">
              <h2>我的优惠券（共{overview?.availableCouponCount || 0}张）</h2>
              <span>最新抽中的券会优先展示在前面</span>
            </div>

            {couponList.length === 0 ? (
              <div className="coupon-empty">暂时还没有可用优惠券，先去抽一次试试手气。</div>
            ) : (
              <>
                <div className="coupon-list">
                  {pagedCoupons.map(coupon => {
                    const data = buildCouponData(coupon)
                    return (
                      <div key={coupon.couponId} className="coupon-card">
                        <div className="coupon-left">
                          <span className="coupon-currency">{data.currency}</span>
                          <span className="coupon-price">{data.price}</span>
                        </div>
                        <div className="coupon-divider"></div>
                        <div className="coupon-right">
                          <div className="coupon-title">{data.mainTitle}</div>
                          <div className="coupon-sub">{data.subTitle}</div>
                          <div className="coupon-time">{data.timeRange}</div>
                        </div>
                        <button className="coupon-btn" onClick={() => navigate('/')}>去使用</button>
                      </div>
                    )
                  })}
                </div>

                {totalCouponPages > 1 && (
                  <div className="coupon-pagination">
                    <button
                      className="page-btn"
                      onClick={() => setCouponPage(page => Math.max(1, page - 1))}
                      disabled={couponPage === 1}
                    >
                      &lt;
                    </button>
                    {Array.from({ length: totalCouponPages }).map((_, index) => {
                      const pageNo = index + 1
                      return (
                        <button
                          key={pageNo}
                          className={`page-btn ${couponPage === pageNo ? 'active' : ''}`}
                          onClick={() => setCouponPage(pageNo)}
                        >
                          {pageNo}
                        </button>
                      )
                    })}
                    <button
                      className="page-btn"
                      onClick={() => setCouponPage(page => Math.min(totalCouponPages, page + 1))}
                      disabled={couponPage === totalCouponPages}
                    >
                      &gt;
                    </button>
                  </div>
                )}
              </>
            )}
          </section>
        </>
      )}

      <Dialog
        visible={!!drawResult}
        title="恭喜中奖"
        content={(
          <div className="reward-dialog">
            <p className="reward-name">{drawResult?.primaryReward?.rewardName || '-'}</p>
            <p className="reward-desc">{drawResult?.primaryReward?.rewardDesc || '奖励已发放到你的账户'}</p>
          </div>
        )}
        confirmText="知道了"
        hideCancelButton
        onConfirm={() => setDrawResult(null)}
        onClose={() => setDrawResult(null)}
      />
    </div>
  )
}

export default PointsPage
