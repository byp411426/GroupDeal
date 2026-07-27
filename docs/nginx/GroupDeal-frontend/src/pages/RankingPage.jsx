import React, { useCallback, useEffect, useState } from 'react'
import { Empty, PullToRefresh, Segmented, Skeleton, Tabs, TabPane } from '@nutui/nutui-react'
import { queryFriendRanking, queryRanking, queryUserRanking } from '../api/social.js'
import { getCurrentUser, getUserRole } from '../utils/auth.js'
import './RankingPage.css'

const RANK_TYPES = [
  { key: 'group_buy_count', name: '拼团榜', unit: '次' },
  { key: 'invite_count', name: '邀请榜', unit: '人' },
  { key: 'friend_count', name: '好友榜', unit: '位' },
]

const MEDAL = ['rank-gold', 'rank-silver', 'rank-bronze']

function RankingPage() {
  const currentUser = getCurrentUser()
  const userId = currentUser?.username
  const role = getUserRole()
  const canParticipate = role === 'USER'

  const [rankType, setRankType] = useState('group_buy_count')
  const [scope, setScope] = useState('all')
  const [loading, setLoading] = useState(true)
  const [list, setList] = useState([])
  const [myRank, setMyRank] = useState(null)

  const currentType = RANK_TYPES.find(t => t.key === rankType) || RANK_TYPES[0]

  // 优先从当前列表里取自己的排名，保证和列表展示一致
  const mineInList = list.find(item => item.userId === userId)
  const myDisplayRank = mineInList?.rank || (myRank?.rank > 0 ? myRank.rank : 0)

  const loadData = useCallback(async () => {
    if (!userId) return
    setLoading(true)
    try {
      const data = scope === 'friend'
        ? await queryFriendRanking(userId, rankType, 50)
        : await queryRanking(rankType, 50)
      setList(data || [])
      if (canParticipate) {
        try {
          const mine = await queryUserRanking(userId, rankType)
          setMyRank(mine)
        } catch (e) {
          setMyRank(null)
        }
      } else setMyRank(null)
    } catch (e) {
      setList([])
      setMyRank(null)
    } finally {
      setLoading(false)
    }
  }, [userId, rankType, scope, canParticipate])

  useEffect(() => {
    if (!canParticipate && scope !== 'all') setScope('all')
  }, [canParticipate, scope])

  useEffect(() => {
    loadData()
  }, [loadData])

  return (
    <div className="ranking-page tab-page page-narrow">
      <header className="ranking-header">
        <div>
          <h1 className="ranking-title">拼团排行榜</h1>
          <p className="ranking-subtitle">
            {canParticipate ? '和好友比一比，谁更能拼' : '业务账号可查看，榜单只统计普通消费者'}
          </p>
        </div>
        {myDisplayRank > 0 && (
          <div className="ranking-mine-chip">
            <span>我的排名</span>
            <strong>No.{myDisplayRank}</strong>
          </div>
        )}
      </header>

      <div className="ranking-controls">
        <Tabs
          value={rankType}
          activeType="line"
          onChange={(val) => setRankType(val)}
        >
          {RANK_TYPES.map(t => (
            <TabPane key={t.key} title={t.name} value={t.key} />
          ))}
        </Tabs>
        {canParticipate && <div className="ranking-scope">
          <Segmented
            options={[
              { label: '全站榜', value: 'all' },
              { label: '好友榜', value: 'friend' },
            ]}
            value={scope}
            onChange={(val) => setScope(val)}
          />
        </div>}
      </div>

      <PullToRefresh onRefresh={loadData} pullingText="下拉刷新" canReleaseText="松开刷新" refreshingText="加载中..." completeText="刷新完成">
        {loading ? (
          <div className="ranking-skeleton"><Skeleton rows={6} animated /></div>
        ) : list.length === 0 ? (
          <Empty
            description={scope === 'friend' ? '好友中还没有上榜数据，快去邀请好友拼团吧' : '暂无排行数据'}
          />
        ) : (
          <ul className="ranking-list">
            {list.map((item, index) => {
              const isMe = item.userId === userId
              const medalClass = MEDAL[item.rank - 1] || ''
              return (
                <li key={`${item.userId}-${item.rank}`} className={`ranking-item ${isMe ? 'ranking-me' : ''}`}>
                  <span className={`ranking-no ${medalClass}`}>
                    {item.rank <= 3 ? item.rank : `No.${item.rank}`}
                  </span>
                  <span className="ranking-user">
                    {item.userId}
                    {isMe && <em className="ranking-me-tag">我</em>}
                  </span>
                  <span className="ranking-score">
                    {item.score}
                    <i>{currentType.unit}</i>
                  </span>
                </li>
              )
            })}
          </ul>
        )}
      </PullToRefresh>
    </div>
  )
}

export default RankingPage
