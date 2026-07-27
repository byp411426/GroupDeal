import React, { useCallback, useEffect, useState } from 'react'
import { Button, Dialog, Empty, Skeleton, Tabs, TabPane, Toast } from '@nutui/nutui-react'
import {
  handleFriendRequest,
  markAllRead,
  markNotificationRead,
  queryNotifications,
  queryPendingRequests,
} from '../api/social.js'
import { sortNewestFirst } from '../components/notificationSort.js'
import { getCurrentUser } from '../utils/auth.js'
import './NoticePage.css'

function NoticePage() {
  const currentUser = getCurrentUser()
  const userId = currentUser?.username

  const [tab, setTab] = useState('notice')
  const [loading, setLoading] = useState(true)
  const [notifications, setNotifications] = useState([])
  const [requests, setRequests] = useState([])
  const [handlingId, setHandlingId] = useState('')

  const loadNotifications = useCallback(async () => {
    if (!userId) return
    setLoading(true)
    try {
      const data = await queryNotifications(userId, null, 50)
      setNotifications(sortNewestFirst(data || []))
    } catch (e) {
      Toast.show({ content: e.message || '通知加载失败' })
    } finally {
      setLoading(false)
    }
  }, [userId])

  const loadRequests = useCallback(async () => {
    if (!userId) return
    setLoading(true)
    try {
      const data = await queryPendingRequests(userId)
      setRequests(sortNewestFirst(data || []))
    } catch (e) {
      Toast.show({ content: e.message || '好友申请加载失败' })
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    if (tab === 'notice') {
      loadNotifications()
    } else {
      loadRequests()
    }
  }, [tab, loadNotifications, loadRequests])

  const handleReadOne = async (item) => {
    if (item.isRead === 1) return
    try {
      await markNotificationRead(item.notificationId)
      setNotifications(prev => prev.map(n =>
        n.notificationId === item.notificationId ? { ...n, isRead: 1 } : n
      ))
    } catch (e) {
      // 静默失败
    }
  }

  const handleReadAll = () => {
    Dialog.confirm({
      title: '全部已读',
      content: '确定将所有通知标记为已读吗？',
      onConfirm: async () => {
        try {
          await markAllRead(userId)
          Toast.show({ content: '已全部标记为已读' })
          loadNotifications()
        } catch (e) {
          Toast.show({ content: e.message || '操作失败' })
        }
      },
    })
  }

  const handleRequest = async (item, accept) => {
    setHandlingId(item.requestId)
    try {
      await handleFriendRequest(item.requestId, userId, accept)
      Toast.show({ content: accept ? '已同意，快去好友榜看看TA的排名吧' : '已拒绝' })
      loadRequests()
    } catch (e) {
      Toast.show({ content: e.message || '操作失败' })
    } finally {
      setHandlingId('')
    }
  }

  const formatTime = (time) => {
    if (!time) return ''
    return new Date(time).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
  }

  return (
    <div className="notice-page tab-page page-narrow">
      <header className="notice-header">
        <h1 className="notice-title">消息中心</h1>
        {tab === 'notice' && notifications.some(n => n.isRead !== 1) && (
          <button className="notice-readall" onClick={handleReadAll}>全部已读</button>
        )}
      </header>

      <Tabs value={tab} activeType="line" onChange={(val) => setTab(val)}>
        <TabPane title="系统通知" value="notice" />
        <TabPane title={`好友申请${requests.length > 0 ? `(${requests.length})` : ''}`} value="request" />
      </Tabs>

      {loading ? (
        <div className="notice-skeleton"><Skeleton rows={5} animated /></div>
      ) : tab === 'notice' ? (
        notifications.length === 0 ? (
          <Empty description="暂无通知" />
        ) : (
          <ul className="notice-list">
            {notifications.map(item => (
              <li
                key={item.notificationId}
                className={`notice-item ${item.isRead === 1 ? 'notice-read' : 'notice-unread'}`}
                onClick={() => handleReadOne(item)}
              >
                <div className="notice-item-head">
                  <span className="notice-item-title">{item.title}</span>
                  <span className="notice-item-time">{formatTime(item.createTime)}</span>
                </div>
                <p className="notice-item-content">{item.content}</p>
              </li>
            ))}
          </ul>
        )
      ) : (
        requests.length === 0 ? (
          <Empty description="暂无好友申请" />
        ) : (
          <ul className="request-list">
            {requests.map(item => (
              <li key={item.requestId} className="request-item">
                <div className="request-info">
                  <span className="request-user">{item.fromUserId}</span>
                  {item.message && <p className="request-message">“{item.message}”</p>}
                  <span className="request-time">{formatTime(item.createTime)}</span>
                </div>
                <div className="request-actions">
                  <Button
                    size="small"
                    type="primary"
                    loading={handlingId === item.requestId}
                    onClick={() => handleRequest(item, true)}
                  >
                    同意
                  </Button>
                  <Button
                    size="small"
                    disabled={handlingId === item.requestId}
                    onClick={() => handleRequest(item, false)}
                  >
                    拒绝
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        )
      )}
    </div>
  )
}

export default NoticePage
