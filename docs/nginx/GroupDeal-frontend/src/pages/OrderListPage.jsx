import React, { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Dialog, Empty, Skeleton, Toast } from '@nutui/nutui-react'
import PageHeader from '../components/PageHeader.jsx'
import PaymentModal from '../components/PaymentModal.jsx'
import { getCurrentUser, isLoggedIn } from '../utils/auth.js'
import { cancelOrder, queryUserOrderList, refundOrder } from '../api/product.js'
import { MALL_API_BASE_URL } from '../config/env.js'
import {
  closePaymentWindow,
  extractOutTradeNo,
  openPaymentWindow,
  writePayForm,
} from '../components/paymentWindow.js'
import './OrderListPage.css'

const PAY_TIMEOUT_SECONDS = 30 * 60

const ORDER_TABS = [
  { key: 'all', name: '全部' },
  { key: 'pending', name: '待支付' },
  { key: 'teaming', name: '拼团中' },
  { key: 'deliver', name: '待发货' },
  { key: 'refund', name: '退款售后' },
]

function OrderListPage() {
  const navigate = useNavigate()
  const currentUser = getCurrentUser()
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [tab, setTab] = useState('all')
  const [nowTs, setNowTs] = useState(Date.now())
  const [payingOrder, setPayingOrder] = useState(null)
  const [repayingOrderId, setRepayingOrderId] = useState('')
  const [submittingRefund, setSubmittingRefund] = useState('')
  const payWindowRef = useRef(null)

  const timeoutHandledRef = useRef(new Set())
  const ordersRef = useRef([])
  const [visibleCount, setVisibleCount] = useState(30)

  useEffect(() => {
    ordersRef.current = orders
  }, [orders])

  const loadOrders = async () => {
    if (!currentUser?.username) {
      setLoading(false)
      setOrders([])
      return
    }
    try {
      setLoading(true)
      const data = await queryUserOrderList(currentUser.username)
      setOrders(data || [])
      setVisibleCount(30)
    } catch (err) {
      Toast.show({ content: err.message || '订单加载失败' })
      setOrders([])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (!isLoggedIn()) {
      navigate('/login', { state: { from: '/orders' } })
      return
    }
    loadOrders()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    // 倒计时按秒刷新即可；勿与超时取消绑在同一高频循环里
    const timer = window.setInterval(() => {
      setNowTs(Date.now())
    }, 1000)
    return () => window.clearInterval(timer)
  }, [])

  const getRemainSeconds = (order) => {
    if (!order?.createTime) return 0
    const created = new Date(order.createTime).getTime()
    const elapsed = Math.floor((nowTs - created) / 1000)
    return Math.max(PAY_TIMEOUT_SECONDS - elapsed, 0)
  }

  useEffect(() => {
    if (!currentUser?.username) return undefined
    let cancelled = false
    const sweepExpired = async () => {
      const list = ordersRef.current || []
      const expiredOrders = list
        .filter(order => order.status === 0)
        .filter(order => {
          if (!order?.createTime) return false
          const created = new Date(order.createTime).getTime()
          const elapsed = Math.floor((Date.now() - created) / 1000)
          return PAY_TIMEOUT_SECONDS - elapsed <= 0
        })
        .filter(order => !timeoutHandledRef.current.has(order.outTradeNo))
        .slice(0, 3)
      if (expiredOrders.length === 0) return

      expiredOrders.forEach(order => timeoutHandledRef.current.add(order.outTradeNo))
      try {
        await Promise.all(expiredOrders.map(order => cancelOrder({
          userId: currentUser.username,
          outTradeNo: order.outTradeNo,
        })))
        if (!cancelled) await loadOrders()
      } catch (_) {
        // 忽略单次超时清理失败，避免打挂页面
      }
    }
    // 打开页面稍后再清一批，之后最多每 60s，避免每秒重拉 500+ 单
    const first = window.setTimeout(sweepExpired, 3000)
    const timer = window.setInterval(sweepExpired, 60_000)
    return () => {
      cancelled = true
      window.clearTimeout(first)
      window.clearInterval(timer)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentUser?.username])

  const filteredOrders = useMemo(() => {
    let list
    switch (tab) {
      case 'pending':
        list = orders.filter(o => o.status === 0)
        break
      case 'teaming':
        list = orders.filter(o => o.status === 1 && o.teamStatus === 0)
        break
      case 'deliver':
        list = orders.filter(o => o.status === 1 && o.teamStatus !== 0 && (o.deliveryStatus == null || o.deliveryStatus === 0))
        break
      case 'refund':
        list = orders.filter(o => o.status === 2 || o.refundStatus)
        break
      default:
        list = orders
    }
    return list
  }, [orders, tab])

  const visibleOrders = useMemo(
    () => filteredOrders.slice(0, visibleCount),
    [filteredOrders, visibleCount]
  )

  const getStatusClass = (status) => {
    switch (status) {
      case 0: return 'status-pending'
      case 1: return 'status-completed'
      case 2: return 'status-canceled'
      default: return ''
    }
  }

  const getRefundStatusClass = (refundStatus) => {
    switch (refundStatus) {
      case 'REFUND_PROCESSING': return 'refund-processing'
      case 'REFUND_FAIL': return 'refund-warning'
      case 'REFUNDED':
      case 'NO_PAY_CANCELED':
        return 'refund-success'
      default: return ''
    }
  }

  const formatDate = (dateStr) => {
    if (!dateStr) return '-'
    return new Date(dateStr).toLocaleString('zh-CN')
  }

  const formatRemain = (seconds) => {
    const m = Math.floor(seconds / 60).toString().padStart(2, '0')
    const s = (seconds % 60).toString().padStart(2, '0')
    return `${m}:${s}`
  }

  const canRefundFallback = (order) => {
    if (!order || order.status == null) return false
    if (order.status === 0) return true
    return order.status === 1 && (order.deliveryStatus == null || order.deliveryStatus === 0)
  }

  const refundButtonTextFallback = (order) => {
    if (order?.refundButtonText) return order.refundButtonText
    if (order?.status === 0) return '取消订单'
    if (canRefundFallback(order)) return '申请退款'
    return ''
  }

  const handleRefund = (order) => {
    const confirmText = order.status === 0
      ? `确认取消订单 ${order.orderId} 吗？已锁定的优惠券会自动返还。`
      : `确认提交${order.refundButtonText || '退单'}吗？系统会根据拼团状态自动走退款或售后审核。`

    Dialog.confirm({
      title: '操作确认',
      content: confirmText,
      onConfirm: async () => {
        try {
          setSubmittingRefund(order.outTradeNo)
          let result
          if (order.status === 0) {
            result = await cancelOrder({
              userId: currentUser.username,
              outTradeNo: order.outTradeNo,
            })
            Toast.show({ content: result ? '订单已取消，库存和优惠券已自动回退' : '订单取消请求已提交' })
          } else {
            result = await refundOrder({
              userId: currentUser.username,
              outTradeNo: order.outTradeNo,
              refundReason: order.teamStatus === 0 ? '用户申请未成团退款' : '用户申请已成团退款',
              triggerSource: 'order-list-page',
            })
            Toast.show({ content: result?.message || '退单申请已提交，请留意订单状态' })
          }
          await loadOrders()
        } catch (err) {
          Toast.show({ content: err.message || '操作失败' })
        } finally {
          setSubmittingRefund('')
        }
      },
    })
  }

  const handleRepay = async (order) => {
    let payWindow = null
    setRepayingOrderId(order.orderId)
    try {
      // 同步预开窗口，保留当前点击手势，避免异步请求后被浏览器拦截。
      payWindow = openPaymentWindow(() => window.open('', '_blank'))
      payWindowRef.current = payWindow

      const response = await fetch(`${MALL_API_BASE_URL}/api/v1/alipay/create_pay_order`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          userId: currentUser.username,
          productId: order.goodsId,
          teamId: order.teamId,
          activityId: order.activityId,
          goodsId: order.goodsId,
          couponId: order.couponId || undefined,
          source: 's01',
          channel: 'c01',
        }),
      })
      const raw = await response.text()
      if (!raw) {
        throw new Error(`支付服务无响应（HTTP ${response.status}）`)
      }

      let result
      try {
        result = JSON.parse(raw)
      } catch (_) {
        throw new Error(`支付服务返回异常（HTTP ${response.status}）`)
      }
      if (result.code !== '0000' || !result.data) {
        throw new Error(result.info || '拉起支付失败，请稍后重试')
      }

      writePayForm(payWindow, result.data)
      setPayingOrder({
        ...order,
        outTradeNo: extractOutTradeNo(result.data, order.outTradeNo),
      })
    } catch (err) {
      closePaymentWindow(payWindow)
      payWindowRef.current = null
      Toast.show({ content: err.message || '拉起支付失败，请重试' })
    } finally {
      setRepayingOrderId('')
    }
  }

  return (
    <div className="order-list-page sub-page page-narrow">
      <PageHeader title="我的订单" right={<button className="order-refresh" onClick={loadOrders}>刷新</button>} />

      <div className="order-tabs">
        {ORDER_TABS.map((t) => (
          <button
            key={t.key}
            type="button"
            className={`order-tab ${tab === t.key ? 'active' : ''}`}
            onClick={() => setTab(t.key)}
          >
            {t.name}
          </button>
        ))}
      </div>

      {orders.some(o => o.status === 0) && (
        <div className="pay-tip">
          未支付订单请在 30 分钟内完成支付，超时系统会自动关闭并返还优惠券。
        </div>
      )}

      {loading ? (
        <div className="order-skeleton"><Skeleton rows={5} animated /></div>
      ) : filteredOrders.length === 0 ? (
        <Empty description={tab === 'all' ? '暂无订单记录' : '该状态下暂无订单'}>
          <button className="btn-go-shopping" onClick={() => navigate('/')}>去购物</button>
        </Empty>
      ) : (
        <div className="order-list">
          {visibleOrders.map(order => {
            const remainSeconds = getRemainSeconds(order)
            const canRepay = order.status === 0 && remainSeconds > 0
            const canRefund = typeof order.canRefund === 'boolean' ? order.canRefund : canRefundFallback(order)
            const refundButtonText = refundButtonTextFallback(order)
            return (
              <div key={order.orderId} className="order-card">
                <div className="order-card-header">
                  <span className="order-id">订单号: {order.orderId}</span>
                  <span className={`order-status ${getStatusClass(order.status)}`}>
                    {order.statusDesc}
                  </span>
                </div>
                <div className="order-card-body">
                  <div className="order-info-row">
                    <span className="value goods-name-text">{order.goodsName || order.goodsId}</span>
                  </div>
                  <div className="order-info-row">
                    <span className="label">团号:</span>
                    <span className="value team-id">{order.teamId}</span>
                  </div>
                  <div className="order-info-row">
                    <span className="label">实付:</span>
                    <span className="value price">¥{order.payPrice}</span>
                  </div>
                  {order.status === 0 && (
                    <div className="order-info-row">
                      <span className="label">支付倒计时:</span>
                      <span className={`value ${canRepay ? 'countdown' : 'timeout'}`}>
                        {canRepay ? formatRemain(remainSeconds) : '已超时'}
                      </span>
                    </div>
                  )}
                  {order.refundStatusDesc && (
                    <div className="refund-row">
                      <span className="label">售后状态:</span>
                      <span className={`refund-badge ${getRefundStatusClass(order.refundStatus)}`}>
                        {order.refundStatusDesc}
                      </span>
                    </div>
                  )}
                </div>
                <div className="order-card-footer">
                  <span className="order-time">{formatDate(order.createTime)}</span>
                  <div className="order-actions">
                    {canRefund && (
                      <button
                        className="btn-refund"
                        disabled={submittingRefund === order.outTradeNo}
                        onClick={() => handleRefund(order)}
                      >
                        {submittingRefund === order.outTradeNo ? '提交中...' : refundButtonText}
                      </button>
                    )}
                    {canRepay && (
                      <button
                        className="btn-repay"
                        disabled={repayingOrderId === order.orderId}
                        onClick={() => void handleRepay(order)}
                      >
                        {repayingOrderId === order.orderId ? '正在拉起支付...' : '重新支付'}
                      </button>
                    )}
                  </div>
                </div>
              </div>
            )
          })}
          {visibleCount < filteredOrders.length && (
            <button
              className="btn-go-shopping"
              style={{ width: '100%', marginTop: 12 }}
              onClick={() => setVisibleCount((n) => n + 30)}
            >
              加载更多（还有 {filteredOrders.length - visibleCount} 单）
            </button>
          )}
        </div>
      )}

      <PaymentModal
        isOpen={!!payingOrder}
        amount={payingOrder?.payPrice || 0}
        orderType="repay"
        lockResult={payingOrder ? { orderId: payingOrder.orderId, outTradeNo: payingOrder.outTradeNo } : null}
        orderInfo={{
          userId: currentUser?.username,
          source: 's01',
          channel: 'c01',
        }}
        cancelOnClose={false}
        onClose={() => setPayingOrder(null)}
        onConfirm={() => {
          closePaymentWindow(payWindowRef.current)
          payWindowRef.current = null
          setPayingOrder(null)
          loadOrders()
        }}
      />
    </div>
  )
}

export default OrderListPage
