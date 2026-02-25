/**
 * auth.js - 认证工具函数
 *
 * 封装与用户登录状态相关的所有操作：
 * - 登录：将用户信息写入 Cookie
 * - 登出：清除 Cookie
 * - 获取当前用户：从 Cookie 读取用户信息
 * - 检查是否已登录
 *
 * 为什么用 Cookie 而不是 localStorage？
 * Cookie 可以设置过期时间，且在同域下自动携带，适合简单的会话管理。
 * 本项目是演示项目，使用 Cookie 存储用户名即可。
 */
import Cookies from 'js-cookie'

// Cookie 中存储用户信息的键名
const USER_KEY = 'groupdeal_user'

/**
 * 登录：将用户信息序列化后存入 Cookie
 * @param {string} username - 用户名
 * @param {string} password - 密码（演示项目，实际不应存密码）
 */
export function login(username, password) {
  // 将用户对象转为 JSON 字符串存入 Cookie，有效期 7 天
  Cookies.set(USER_KEY, JSON.stringify({ username, loginTime: Date.now() }), { expires: 7 })
}

/**
 * 登出：删除 Cookie 中的用户信息
 */
export function logout() {
  Cookies.remove(USER_KEY)
}

/**
 * 获取当前登录用户信息
 * @returns {object|null} 用户对象 { username, loginTime } 或 null（未登录）
 */
export function getCurrentUser() {
  const raw = Cookies.get(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    // JSON 解析失败说明 Cookie 数据损坏，清除并返回 null
    Cookies.remove(USER_KEY)
    return null
  }
}

/**
 * 检查用户是否已登录
 * @returns {boolean} true 表示已登录
 */
export function isLoggedIn() {
  return getCurrentUser() !== null
}
