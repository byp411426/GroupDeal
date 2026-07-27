/**
 * product.js - 商品相关 API 接口
 */

import { API_BASE_URL } from '../config/env'

/**
 * 安全 JSON 解析：防止后端返回空 body 时 res.json() 抛 "Unexpected end of JSON input"
 */
async function safeJson(res) {
  const text = await res.text()
  if (!text) throw new Error('服务器响应为空，请稍后重试')
  try {
    return JSON.parse(text)
  } catch (e) {
    throw new Error('服务器响应格式异常，请稍后重试')
  }
}

/**
 * 查询拼团营销配置
 * @param {string} userId - 用户ID
 * @param {string} goodsId - 商品ID
 * @param {string} source - 渠道（默认 's01'）
 * @param {string} channel - 来源（默认 'c01'）
 * @returns {Promise<object>} 商品配置数据
 */
export async function queryGroupBuyMarketConfig(userId, goodsId, source = 's01', channel = 'c01') {
  try {
    const response = await fetch(`${API_BASE_URL}/index/query_group_buy_market_config`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        userId,
        source,
        channel,
        goodsId,
      }),
    })

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`)
    }

    const result = await safeJson(response)

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '查询失败')
    }
  } catch (error) {
    console.error('查询拼团营销配置失败:', error)
    // 提供更详细的错误信息
    if (error.message.includes('Failed to fetch')) {
      throw new Error('无法连接到服务器，请检查后端服务是否运行')
    } else if (error.message.includes('NetworkError')) {
      throw new Error('网络错误，请检查网络连接')
    }
    throw error
  }
}

/**
 * 锁单接口
 * @param {object} params - 锁单参数
 * @returns {Promise<object>} 锁单结果
 */
export async function lockMarketPayOrder(params) {
  try {
    const response = await fetch(`${API_BASE_URL}/trade/lock_market_pay_order`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(params),
    })

    const raw = await response.text()
    if (!raw) {
      throw new Error('拼团锁单无响应，请确认 GroupDeal 18093 已启动')
    }
    let result
    try {
      result = JSON.parse(raw)
    } catch (e) {
      throw new Error('拼团锁单返回异常')
    }

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '锁单失败')
    }
  } catch (error) {
    console.error('锁单失败:', error)
    throw error
  }
}

/**
 * 结算接口
 * @param {object} params - 结算参数
 * @returns {Promise<object>} 结算结果
 */
export async function settlementMarketPayOrder(params) {
  try {
    const response = await fetch(`${API_BASE_URL}/trade/settlement_market_pay_order`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(params),
    })

    const result = await safeJson(response)

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '结算失败')
    }
  } catch (error) {
    console.error('结算失败:', error)
    throw error
  }
}

/**
 * 取消订单接口
 * @param {object} params - 取消订单参数
 * @returns {Promise<boolean>} 取消结果
 */
export async function cancelOrder(params) {
  try {
    const response = await fetch(`${API_BASE_URL}/trade/cancel_order`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(params),
    })

    const result = await safeJson(response)

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '取消订单失败')
    }
  } catch (error) {
    console.error('取消订单失败:', error)
    throw error
  }
}

export async function refundOrder(params) {
  try {
    const response = await fetch(`${API_BASE_URL}/trade/refund_order`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(params),
    })

    const result = await safeJson(response)

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '退单失败')
    }
  } catch (error) {
    console.error('退单失败:', error)
    throw error
  }
}

/**
 * 查询用户订单列表
 * @param {string} userId - 用户ID
 * @returns {Promise<array>} 订单列表
 */
export async function queryUserOrderList(userId) {
  try {
    const response = await fetch(`${API_BASE_URL}/trade/query_user_order_list?userId=${userId}`, {
      method: 'GET',
    })

    const result = await safeJson(response)

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '查询订单失败')
    }
  } catch (error) {
    console.error('查询订单失败:', error)
    throw error
  }
}
