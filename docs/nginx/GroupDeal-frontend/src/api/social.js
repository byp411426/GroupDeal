/**
 * social.js - 社交相关 API 接口
 * 好友关系 / 通知中心 / 排行榜
 */

import { API_BASE_URL } from '../config/env'
import { getAuthHeaders } from '../utils/auth.js'

async function request(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      ...getAuthHeaders(),
      ...(options.headers || {}),
    },
  })
  const result = await response.json()
  if (result.code !== '0000') {
    throw new Error(result.info || '请求失败')
  }
  return result.data
}

// ==================== 好友 ====================

/** 发送好友申请 */
export async function sendFriendRequest(fromUserId, toUserId, message = '') {
  return request(`${API_BASE_URL}/social/send_friend_request`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ fromUserId, toUserId, message }),
  })
}

/** 处理好友申请 accept: true同意/false拒绝 */
export async function handleFriendRequest(requestId, userId, accept) {
  return request(`${API_BASE_URL}/social/handle_friend_request`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ requestId, userId, accept }),
  })
}

/** 查询待处理好友申请 */
export async function queryPendingRequests(userId) {
  return request(`${API_BASE_URL}/social/pending_requests?userId=${encodeURIComponent(userId)}`)
}

/** 查询好友列表 */
export async function queryFriendList(userId) {
  return request(`${API_BASE_URL}/social/friend_list?userId=${encodeURIComponent(userId)}`)
}

/** 删除好友 */
export async function removeFriend(userId, friendUserId) {
  return request(`${API_BASE_URL}/social/remove_friend?userId=${encodeURIComponent(userId)}&friendUserId=${encodeURIComponent(friendUserId)}`, {
    method: 'POST',
  })
}

// ==================== 通知 ====================

/** 查询通知列表 isRead: 0未读 1已读 不传全部 */
export async function queryNotifications(userId, isRead = null, limit = 50) {
  let url = `${API_BASE_URL}/social/notifications?userId=${encodeURIComponent(userId)}&limit=${limit}`
  if (isRead !== null && isRead !== undefined) {
    url += `&isRead=${isRead}`
  }
  return request(url)
}

/** 查询未读通知数 */
export async function queryUnreadCount(userId) {
  return request(`${API_BASE_URL}/social/unread_count?userId=${encodeURIComponent(userId)}`)
}

/** 标记单条通知已读 */
export async function markNotificationRead(notificationId) {
  return request(`${API_BASE_URL}/social/mark_read?notificationId=${encodeURIComponent(notificationId)}`, {
    method: 'POST',
  })
}

/** 全部标记已读 */
export async function markAllRead(userId) {
  return request(`${API_BASE_URL}/social/mark_all_read?userId=${encodeURIComponent(userId)}`, {
    method: 'POST',
  })
}

// ==================== 排行榜 ====================

/** 查询全站排行榜 */
export async function queryRanking(rankingType, n = 50) {
  return request(`${API_BASE_URL}/social/ranking?rankingType=${encodeURIComponent(rankingType)}&n=${n}`)
}

/** 查询好友排行榜 */
export async function queryFriendRanking(userId, rankingType, n = 50) {
  return request(`${API_BASE_URL}/social/friend_ranking?userId=${encodeURIComponent(userId)}&rankingType=${encodeURIComponent(rankingType)}&n=${n}`)
}

/** 查询当前用户排名 */
export async function queryUserRanking(userId, rankingType) {
  return request(`${API_BASE_URL}/social/user_ranking?userId=${encodeURIComponent(userId)}&rankingType=${encodeURIComponent(rankingType)}`)
}
