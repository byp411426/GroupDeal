/**
 * PaymentModal.jsx - 支付弹窗组件
 *
 * 功能：
 * 1. 弹出遮罩层 + 支付卡片
 * 2. 展示支付金额和支付宝收银台状态
 * 3. 打开时启动轮询，自动检测支付状态
 * 4. 「取消支付」关闭弹窗
 * 5. 「支付完成」手动触发状态检查
 *
 * Props：
 * @param {boolean} isOpen     - 是否显示弹窗
 * @param {number}  amount     - 支付金额（元）
 * @param {string}  orderType  - 订单类型
 * @param {object}  lockResult - 锁单结果（包含outTradeNo等）
 * @param {object}  orderInfo  - 订单信息
 * @param {Function} onClose   - 关闭弹窗的回调函数
 * @param {Function} onConfirm - 支付完成的回调函数
 */
import React, { useState, useEffect, useRef } from 'react'
import { queryUserOrderList } from '../api/product.js'
import { isOrderPaid } from './paymentStatus.js'
import { reconcilePayment } from './paymentReconcile.js'
import './PaymentModal.css'

function PaymentModal({ isOpen, amount, orderType, lockResult, orderInfo, onClose, onConfirm, cancelOnClose = true }) {
  const [loading, setLoading] = useState(false)
  const [canceling, setCanceling] = useState(false)
  const [error, setError] = useState('')
  const [step, setStep] = useState('scan') // 'scan' | 'processing' | 'success'
  const pollRef = useRef(null)
  const pollCountRef = useRef(0)
  const confirmTimerRef = useRef(null)
  const onConfirmRef = useRef(onConfirm)
  const outTradeNo = lockResult?.outTradeNo
  const orderId = lockResult?.orderId
  const userId = orderInfo?.userId

  useEffect(() => {
    onConfirmRef.current = onConfirm
  }, [onConfirm])

  // 轮询：每3秒检查订单状态，最多40次(120秒)
  useEffect(() => {
    if (!isOpen || !outTradeNo || !userId) return undefined

    let disposed = false
    pollCountRef.current = 0
    setError('')
    setStep('scan')

    const checkStatus = async () => {
      if (disposed) return
      pollCountRef.current++

      try {
        const orders = await queryUserOrderList(userId)
        if (disposed) return

        const myOrder = orders?.find(o =>
          o.outTradeNo === outTradeNo ||
          o.orderId === orderId
        )

        if (isOrderPaid(myOrder)) {
          setStep('success')
          confirmTimerRef.current = window.setTimeout(() => {
            if (!disposed) onConfirmRef.current?.()
          }, 800)
          return
        }
      } catch (e) {
        // 临时网络失败继续轮询，最终一次失败会显示超时提示
      }

      if (disposed) return
      if (pollCountRef.current >= 40) {
        setError('支付结果确认超时，请稍后在订单列表查看')
        return
      }
      pollRef.current = window.setTimeout(checkStatus, 3000)
    }

    void checkStatus()
    return () => {
      disposed = true
      window.clearTimeout(pollRef.current)
      window.clearTimeout(confirmTimerRef.current)
    }
  }, [isOpen, outTradeNo, orderId, userId])

  // 所有 Hooks 必须在条件返回之前调用，避免弹窗开关时 Hooks 顺序变化。
  if (!isOpen) return null

  const handleOverlayClick = (e) => {
    if (e.target === e.currentTarget && !loading && !canceling) onClose()
  }

  const handleCancel = async () => {
    // 关闭弹窗不等于取消交易。支付状态只能由支付服务或后端超时任务决定，
    // 否则用户在支付宝完成付款后关闭遮罩会把已付款订单误取消。
    onClose()
  }

  /**
   * 手动"支付完成"：立即查一次状态
   */
  const handlePayConfirm = async () => {
    if (!lockResult || !lockResult.outTradeNo) {
      setError('订单信息不完整，请重新下单')
      return
    }

    setLoading(true)
    setError('')
    setStep('processing')

    try {
      const payment = await reconcilePayment(lockResult.outTradeNo)
      if (payment.paid) {
        setStep('success')
        confirmTimerRef.current = window.setTimeout(() => onConfirmRef.current?.(), 800)
        return
      }

      const orders = await queryUserOrderList(orderInfo.userId)
      const myOrder = orders?.find(o =>
        o.outTradeNo === lockResult.outTradeNo ||
        o.orderId === lockResult.orderId
      )
      if (isOrderPaid(myOrder)) {
        setStep('success')
        confirmTimerRef.current = window.setTimeout(() => onConfirmRef.current?.(), 800)
      } else {
        // 未检测到支付，回退到扫码状态
        setStep('scan')
        setError('支付宝暂未确认到账，请稍后再试；订单不会因关闭弹窗被取消')
      }
    } catch (err) {
      setStep('scan')
      setError(err.message || '查询失败，请重试')
    } finally {
      setLoading(false)
    }
  }

  const getOrderTypeText = () => {
    switch (orderType) {
      case 'single': return '🛒 单独购买'
      case 'join': return '👥 参与拼团'
      case 'repay': return '💳 未支付订单重付'
      default: return '🎉 开团购买'
    }
  }

  return (
    <div className="modal-overlay" onClick={handleOverlayClick}>
      <div className="modal-card">
        <h2 className="modal-title">
          {step === 'processing' ? '支付处理中...' : step === 'success' ? '✅ 支付成功' : '等待支付'}
        </h2>

        <div className={`modal-order-type ${orderType === 'single' ? 'single' : 'group'}`}>
          {getOrderTypeText()}
        </div>

        <p className="modal-amount">
          支付金额 <span className="modal-price">¥{amount}</span>
        </p>

        {lockResult?.orderId && (
          <p className="modal-order-no">订单号: {lockResult.orderId}</p>
        )}

        <div className="modal-qrcode">
          {step === 'processing' ? (
            <div className="processing-spinner">
              <div className="spinner"></div>
              <p>正在处理订单...</p>
            </div>
          ) : step === 'success' ? (
            <div className="processing-spinner">
              <p style={{ fontSize: '32px' }}>🎉</p>
              <p>支付成功！</p>
            </div>
          ) : (
            <div className="processing-spinner">
              <p style={{ fontSize: '22px', fontWeight: 700 }}>支付宝</p>
              <p>支付宝收银台已在新窗口打开</p>
              <p style={{ fontSize: '12px', color: '#999', marginTop: '8px' }}>请在收银台页面完成付款</p>
            </div>
          )}
        </div>

        {error && <p className="modal-error">{error}</p>}

        <p className="modal-tip">
          {step === 'processing' ? '请稍候，正在处理您的订单...' :
           step === 'success' ? '拼团订单已创建' :
           '付款完成后，订单状态会自动更新'}
        </p>

        <div className="modal-actions">
          {step !== 'success' && (
            <button className="btn-cancel" onClick={handleCancel} disabled={loading || canceling}>
              关闭
            </button>
          )}
          {step !== 'success' && (
            <button className="btn-confirm" onClick={handlePayConfirm} disabled={loading || canceling}>
              {loading ? '处理中...' : '支付完成'}
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

export default PaymentModal
