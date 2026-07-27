// 开发默认走 Vite 同源代理，避免直连端口被拦截/连错
const DEFAULT_API_BASE_URL = '/api/v1/gbm'

export const API_BASE_URL = (import.meta.env?.VITE_API_BASE_URL || DEFAULT_API_BASE_URL).replace(/\/+$/, '')

export const API_ORIGIN = (() => {
  try {
    if (API_BASE_URL.startsWith('/')) {
      return typeof window !== 'undefined' ? window.location.origin : 'http://127.0.0.1:3000'
    }
    return new URL(API_BASE_URL).origin
  } catch (error) {
    console.warn('VITE_API_BASE_URL 格式不正确，回退到当前站点:', error)
    return typeof window !== 'undefined' ? window.location.origin : 'http://127.0.0.1:3000'
  }
})()

export const MALL_API_BASE_URL = (import.meta.env?.VITE_MALL_API_BASE_URL || '/mall-api').replace(/\/+$/, '')

export const GROUP_BUY_NOTIFY_URL = `${API_ORIGIN}/api/v1/test/group_buy_notify`
