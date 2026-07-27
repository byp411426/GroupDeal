/**
 * risk.js - 风控相关 API
 */

import { API_BASE_URL } from '../config/env'

async function request(url, options = {}) {
  const response = await fetch(url, options)
  const result = await response.json()
  if (result.code !== '0000') {
    throw new Error(result.info || '请求失败')
  }
  return result.data
}

/**
 * 风控检查
 * @param {object} params { userId, action, clientIp, deviceId, userAgent, source, channel }
 */
export async function riskCheck(params) {
  return request(`${API_BASE_URL}/risk/check`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params),
  })
}

/** 查询风控日志 */
export async function queryRiskLogs(userId, limit = 50) {
  return request(`${API_BASE_URL}/risk/logs?userId=${encodeURIComponent(userId)}&limit=${limit}`)
}
