import { API_BASE_URL } from '../config/env'

async function request(url, options = {}) {
  const response = await fetch(url, options)
  const raw = await response.text()
  if (!raw) {
    throw new Error(`服务无响应（HTTP ${response.status}）`)
  }
  let result
  try {
    result = JSON.parse(raw)
  } catch (e) {
    throw new Error(`服务返回异常（HTTP ${response.status}）`)
  }
  if (result.code !== '0000') {
    throw new Error(result.info || '请求失败')
  }
  return result.data
}

export async function queryMarketingOverview(userId) {
  return request(`${API_BASE_URL}/marketing/query_overview?userId=${encodeURIComponent(userId)}`, {
    method: 'GET',
  })
}

export async function checkIn(userId) {
  return request(`${API_BASE_URL}/marketing/check_in?userId=${encodeURIComponent(userId)}`, {
    method: 'POST',
  })
}

export async function drawLottery(userId, source = 's01', channel = 'c01') {
  return request(`${API_BASE_URL}/marketing/draw_lottery`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      userId,
      source,
      channel,
    }),
  })
}

/**
 * 查询下单可用优惠券（按金额试算抵扣与实付）
 */
export async function queryAvailableCoupons({ userId, goodsId, amount, source = 's01', channel = 'c01' }) {
  const params = new URLSearchParams({
    userId,
    goodsId: String(goodsId),
    amount: String(amount),
    source,
    channel,
  })
  return request(`${API_BASE_URL}/marketing/query_available_coupons?${params.toString()}`, {
    method: 'GET',
  })
}
