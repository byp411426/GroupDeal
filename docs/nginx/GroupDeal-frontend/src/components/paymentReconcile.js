import { MALL_API_BASE_URL } from '../config/env.js'

export async function reconcilePayment(outTradeNo) {
  if (!outTradeNo) return { paid: false, status: 'INVALID' }

  const response = await fetch(
    `${MALL_API_BASE_URL}/api/v1/alipay/query_pay_result?outTradeNo=${encodeURIComponent(outTradeNo)}`,
  )
  const result = await response.json()
  if (result.code !== '0000') {
    throw new Error(result.info || '支付结果核验失败')
  }
  return result.data || { paid: false, status: 'UNKNOWN' }
}
