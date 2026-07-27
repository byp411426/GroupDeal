/**
 * dashboard.js - 实时数据看板 API
 */

import { API_BASE_URL } from '../config/env.js'
import { getAuthHeaders } from '../utils/auth.js'

async function request(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      ...getAuthHeaders(),
      ...(options.headers || {}),
    },
  })
  const text = await response.text()
  if (!text) throw new Error('服务器响应为空，请稍后重试')
  let result
  try {
    result = JSON.parse(text)
  } catch (e) {
    throw new Error('服务器响应格式异常，请稍后重试')
  }
  if (result.code !== '0000') {
    throw new Error(result.info || '请求失败')
  }
  return result.data
}

/**
 * 查询实时看板数据
 * @param {string} userId 当前登录用户
 * @param {string} statDate 统计日期 yyyyMMdd，不传查今天
 */
export function buildDashboardUrl(userId, statDate = '') {
  const params = new URLSearchParams({ userId: String(userId || '') })
  if (statDate) params.set('statDate', statDate)
  return `${API_BASE_URL}/dashboard/query_realtime_data?${params.toString()}`
}

export async function queryRealtimeData(userId, statDate = '') {
  if (!userId) throw new Error('请先登录后查看数据看板')
  return request(buildDashboardUrl(userId, statDate))
}

export async function queryDashboardAnalysis(userId, filters = {}) {
  if (!userId) throw new Error('请先登录后查看数据看板')
  const params = new URLSearchParams({ userId })
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) params.set(key, value)
  })
  return request(`${API_BASE_URL}/dashboard/query_analysis?${params.toString()}`)
}
