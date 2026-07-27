/**
 * auth.js - 认证相关 API 接口
 */

import { API_BASE_URL } from '../config/env'

/**
 * 用户登录
 * @param {string} userId - 用户ID
 * @param {string} password - 密码
 * @returns {Promise<object>} 登录结果
 */
export async function loginApi(userId, password) {
  try {
    const response = await fetch(`${API_BASE_URL}/user/login`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        userId,
        password,
      }),
    })

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`)
    }

    const result = await response.json()

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '登录失败')
    }
  } catch (error) {
    console.error('登录失败:', error)
    if (error.message.includes('Failed to fetch')) {
      throw new Error('无法连接到服务器，请检查后端服务是否运行')
    }
    throw error
  }
}

/**
 * 用户注册
 * @param {string} userId - 用户ID
 * @param {string} password - 密码
 * @param {string} nickname - 昵称（可选）
 * @returns {Promise<object>} 注册结果
 */
export async function registerApi(userId, password, nickname = '') {
  try {
    const response = await fetch(`${API_BASE_URL}/user/register`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        userId,
        password,
        nickname: nickname || userId,
      }),
    })

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`)
    }

    const result = await response.json()

    if (result.code === '0000') {
      return result.data
    } else {
      throw new Error(result.info || '注册失败')
    }
  } catch (error) {
    console.error('注册失败:', error)
    if (error.message.includes('Failed to fetch')) {
      throw new Error('无法连接到服务器，请检查后端服务是否运行')
    }
    throw error
  }
}
