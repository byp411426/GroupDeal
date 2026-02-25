/**
 * PaymentModal.jsx - 支付弹窗组件
 *
 * 功能：
 * 1. 弹出遮罩层 + 支付卡片
 * 2. 展示支付金额和二维码图片
 * 3. 「取消支付」关闭弹窗
 * 4. 「支付完成」调用结算接口（锁单已在打开弹窗时完成）
 *
 * Props：
 * @param {boolean} isOpen     - 是否显示弹窗
 * @param {number}  amount     - 支付金额（元）
 * @param {string}  qrCodeSrc  - 二维码图片路径
 * @param {string}  orderType  - 订单类型
 * @param {object}  lockResult - 锁单结果（包含outTradeNo等）
 * @param {object}  orderInfo  - 订单信息
 * @param {Function} onClose   - 关闭弹窗的回调函数
 * @param {Function} onConfirm - 支付完成的回调函数
 */
import React, { useState } from 'react'
import { settlementMarketPayOrder, cancelOrder } from '../api/product.js'
import './PaymentModal.css'

function PaymentModal({ isOpen, amount, qrCodeSrc, orderType, lockResult, orderInfo, onClose, onConfirm }) {
  const [loading, setLoading] = useState(false)
  const [canceling, setCanceling] = useState(false)
  const [error, setError] = useState('')
  const [step, setStep] = useState('scan') // 'scan' | 'processing' | 'success'

  // 弹窗未打开时不渲染任何内容
  if (!isOpen) return null

  /**
   * 处理遮罩层点击
   */
  const handleOverlayClick = (e) => {
    if (e.target === e.currentTarget && !loading && !canceling) {
      handleCancel()
    }
  }

  /**
   * 处理取消支付
   */
  const handleCancel = async () => {
    if (!lockResult || !lockResult.outTradeNo) {
      onClose()
      return
    }

    setCanceling(true)
    setError('')

    try {
      const cancelParams = {
        userId: orderInfo.userId,
        outTradeNo: lockResult.outTradeNo,
      }
      console.log('取消订单参数:', cancelParams)
      await cancelOrder(cancelParams)
      console.log('取消订单成功')
      onClose()
    } catch (err) {
      console.error('取消订单失败:', err)
      // 即使取消失败也关闭弹窗
      onClose()
    } finally {
      setCanceling(false)
    }
  }

  /**
   * 处理支付完成 - 只调用结算接口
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
      // 调用结算接口
      const settlementParams = {
        userId: orderInfo.userId,
        source: orderInfo.source || 's01',
        channel: orderInfo.channel || 'c01',
        outTradeNo: lockResult.outTradeNo,
        outTradeTime: new Date().toISOString().replace('T', ' ').substring(0, 19),
      }

      console.log('结算请求参数:', settlementParams)
      const settlementResult = await settlementMarketPayOrder(settlementParams)
      console.log('结算结果:', settlementResult)

      setStep('success')
      // 通知父组件支付成功
      onConfirm()

    } catch (err) {
      console.error('结算失败:', err)
      setError(err.message || '结算失败，请重试')
      setStep('scan')
    } finally {
      setLoading(false)
    }
  }

  const getOrderTypeText = () => {
    switch (orderType) {
      case 'single': return '🛒 单独购买'
      case 'join': return '👥 参与拼团'
      default: return '🎉 开团购买'
    }
  }

  return (
    <div className="modal-overlay" onClick={handleOverlayClick}>
      <div className="modal-card">
        <h2 className="modal-title">
          {step === 'processing' ? '支付处理中...' : '请扫码支付'}
        </h2>

        <div className={`modal-order-type ${orderType === 'single' ? 'single' : 'group'}`}>
          {getOrderTypeText()}
        </div>

        <p className="modal-amount">
          支付金额 <span className="modal-price">¥{amount}</span>
        </p>

        {lockResult && (
          <p className="modal-order-no">订单号: {lockResult.orderId}</p>
        )}

        <div className="modal-qrcode">
          {step === 'processing' ? (
            <div className="processing-spinner">
              <div className="spinner"></div>
              <p>正在处理订单...</p>
            </div>
          ) : (
            <img src={qrCodeSrc} alt="支付二维码" className="qrcode-img" />
          )}
        </div>

        {error && <p className="modal-error">{error}</p>}

        <p className="modal-tip">
          {step === 'processing' ? '请稍候，正在处理您的订单...' : '请使用微信或支付宝扫码完成支付'}
        </p>

        <div className="modal-actions">
          <button className="btn-cancel" onClick={handleCancel} disabled={loading || canceling}>
            {canceling ? '取消中...' : '取消支付'}
          </button>
          <button className="btn-confirm" onClick={handlePayConfirm} disabled={loading || canceling}>
            {loading ? '处理中...' : '支付完成'}
          </button>
        </div>
      </div>
    </div>
  )
}

export default PaymentModal
