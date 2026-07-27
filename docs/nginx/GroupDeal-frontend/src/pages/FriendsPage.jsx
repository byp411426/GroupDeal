import React, { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Dialog, Empty, Input, Segmented, Skeleton, Swipe, Toast } from '@nutui/nutui-react'
import { Plus } from '@nutui/icons-react'
import PageHeader from '../components/PageHeader.jsx'
import {
  handleFriendRequest,
  queryFriendList,
  queryPendingRequests,
  removeFriend,
  sendFriendRequest,
} from '../api/social.js'
import { getCurrentUser } from '../utils/auth.js'
import './FriendsPage.css'

function FriendsPage() {
  const navigate = useNavigate()
  const currentUser = getCurrentUser()
  const userId = currentUser?.username

  const [friends, setFriends] = useState([])
  const [pendingRequests, setPendingRequests] = useState([])
  const [view, setView] = useState('friends')
  const [loading, setLoading] = useState(true)
  const [addVisible, setAddVisible] = useState(false)
  const [targetUserId, setTargetUserId] = useState('')
  const [requestMessage, setRequestMessage] = useState('')
  const [sending, setSending] = useState(false)

  const loadFriends = useCallback(async () => {
    if (!userId) return
    setLoading(true)
    try {
      const [friendData, requestData] = await Promise.all([
        queryFriendList(userId),
        queryPendingRequests(userId),
      ])
      setFriends(friendData || [])
      setPendingRequests(requestData || [])
    } catch (e) {
      Toast.show({ content: e.message || '好友列表加载失败' })
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    loadFriends()
  }, [loadFriends])

  const handleSendRequest = async () => {
    const target = targetUserId.trim()
    if (!target) {
      Toast.show({ content: '请输入对方的用户ID' })
      return
    }
    if (target === userId) {
      Toast.show({ content: '不能添加自己为好友' })
      return
    }
    setSending(true)
    try {
      await sendFriendRequest(userId, target, requestMessage.trim())
      Toast.show({ content: '好友申请已发送，等待对方通过' })
      setAddVisible(false)
      setTargetUserId('')
      setRequestMessage('')
    } catch (e) {
      Toast.show({ content: e.message || '发送失败' })
    } finally {
      setSending(false)
    }
  }

  const handleRequest = async (requestId, accept) => {
    try {
      await handleFriendRequest(requestId, userId, accept)
      Toast.show({ content: accept ? '已添加为好友' : '已拒绝申请' })
      await loadFriends()
      if (accept) setView('friends')
    } catch (e) {
      Toast.show({ content: e.message || '处理申请失败' })
    }
  }

  const handleRemove = (friend) => {
    Dialog.confirm({
      title: '删除好友',
      content: `确定删除好友「${friend.friendNickname || friend.friendUserId}」吗？`,
      onConfirm: async () => {
        try {
          await removeFriend(userId, friend.friendUserId)
          Toast.show({ content: '已删除' })
          loadFriends()
        } catch (e) {
          Toast.show({ content: e.message || '删除失败' })
        }
      },
    })
  }

  const formatTime = (time) => {
    if (!time) return ''
    return new Date(time).toLocaleDateString('zh-CN')
  }

  return (
    <div className="friends-page sub-page page-narrow">
      <PageHeader
        title="我的好友"
        right={(
          <button className="friends-add" onClick={() => setAddVisible(true)}>
            <Plus width={14} height={14} /> 添加
          </button>
        )}
      />

      <div className="friends-switch">
        <Segmented
          value={view}
          onChange={setView}
          options={[
            { label: `好友 ${friends.length}`, value: 'friends' },
            { label: `新申请 ${pendingRequests.length}`, value: 'requests' },
          ]}
        />
      </div>

      {loading ? (
        <div className="friends-skeleton"><Skeleton rows={5} animated /></div>
      ) : view === 'requests' ? (
        pendingRequests.length === 0 ? (
          <Empty description="暂时没有新的好友申请" />
        ) : (
          <div className="friend-request-list">
            {pendingRequests.map(request => (
              <article className="friend-request-card" key={request.requestId}>
                <div className="friend-avatar">{request.fromUserId?.slice(0, 1)?.toUpperCase()}</div>
                <div className="friend-info">
                  <strong className="friend-name">{request.fromUserId}</strong>
                  <span className="friend-request-message">{request.message || '请求添加你为好友'}</span>
                </div>
                <div className="friend-request-actions">
                  <Button size="small" onClick={() => handleRequest(request.requestId, false)}>拒绝</Button>
                  <Button size="small" type="primary" onClick={() => handleRequest(request.requestId, true)}>同意</Button>
                </div>
              </article>
            ))}
          </div>
        )
      ) : friends.length === 0 ? (
        <Empty description="还没有好友，添加好友一起看排行、互相助力">
          <Button type="primary" size="small" onClick={() => setAddVisible(true)}>添加好友</Button>
        </Empty>
      ) : (
        <div className="friends-list">
          {friends.map(friend => (
            <Swipe
              key={friend.friendUserId}
              rightAction={(
                <Button type="danger" onClick={() => handleRemove(friend)}>删除</Button>
              )}
            >
              <div className="friend-item">
                <div className="friend-avatar">
                  {friend.friendUserId?.slice(0, 1)?.toUpperCase()}
                </div>
                <div className="friend-info">
                  <span className="friend-name">{friend.friendNickname || friend.friendUserId}</span>
                  <span className="friend-meta">ID: {friend.friendUserId} · {formatTime(friend.becomeFriendTime)}成为好友</span>
                </div>
              </div>
            </Swipe>
          ))}
        </div>
      )}

      <Dialog
        visible={addVisible}
        title="添加好友"
        confirmText="发送申请"
        cancelText="取消"
        disableConfirmButton={sending}
        onConfirm={handleSendRequest}
        onCancel={() => setAddVisible(false)}
        onClose={() => setAddVisible(false)}
        content={(
          <div className="add-friend-form">
            <Input
              placeholder="对方用户ID，如 xfg01"
              value={targetUserId}
              maxLength={20}
              onChange={(val) => setTargetUserId(val)}
            />
            <Input
              placeholder="申请留言（可选）"
              value={requestMessage}
              maxLength={50}
              onChange={(val) => setRequestMessage(val)}
            />
          </div>
        )}
      />
    </div>
  )
}

export default FriendsPage
