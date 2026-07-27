import React, { useCallback, useEffect, useMemo, useState } from 'react'
import { Button, Empty, Skeleton, Switch, Toast } from '@nutui/nutui-react'
import PageHeader from '../components/PageHeader.jsx'
import { queryDashboardAnalysis } from '../api/dashboard.js'
import { getCurrentUser, getUserRole } from '../utils/auth.js'
import './DashboardPage.css'

const DATE_RANGES = [
  { value: 1, label: '今天' },
  { value: 7, label: '近 7 天' },
  { value: 30, label: '近 30 天' },
]

function formatDate(date) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}${m}${d}`
}

function money(value) {
  return `¥${Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })}`
}

function DashboardPage() {
  const user = getCurrentUser()
  const userId = user?.username
  const role = getUserRole()
  const [rangeDays, setRangeDays] = useState(1)
  const [categoryId, setCategoryId] = useState('')
  const [spuId, setSpuId] = useState('')
  const [merchantId, setMerchantId] = useState('')
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [autoRefresh, setAutoRefresh] = useState(false)

  const dateRange = useMemo(() => {
    const end = new Date()
    const start = new Date()
    start.setDate(start.getDate() - rangeDays + 1)
    return { startDate: formatDate(start), endDate: formatDate(end) }
  }, [rangeDays])

  const filters = useMemo(() => ({
    ...dateRange,
    categoryId,
    spuId,
    merchantId: role === 'ADMIN' ? merchantId : '',
  }), [dateRange, categoryId, spuId, merchantId, role])

  const loadData = useCallback(async (silent = false) => {
    if (!userId) return
    if (!silent) setLoading(true)
    try {
      setData(await queryDashboardAnalysis(userId, filters))
    } catch (error) {
      if (!silent) Toast.show({ content: error.message || '经营数据加载失败' })
    } finally {
      if (!silent) setLoading(false)
    }
  }, [userId, filters])

  useEffect(() => { loadData() }, [loadData])

  useEffect(() => {
    if (!autoRefresh) return undefined
    const timer = window.setInterval(() => loadData(true), 15000)
    return () => window.clearInterval(timer)
  }, [autoRefresh, loadData])

  const categories = data?.categories || []
  const products = data?.products || []
  const merchants = useMemo(() => {
    const map = new Map()
    products.forEach(item => {
      if (item.merchantId) map.set(item.merchantId, `商家 ${item.merchantId}`)
    })
    return Array.from(map.entries())
  }, [products])
  const overview = data?.overview || {}

  const selectCategory = (value) => {
    setCategoryId(value)
    setSpuId('')
  }

  const kpis = [
    { label: '成交金额 GMV', value: money(overview.gmv), tone: 'orange' },
    { label: '支付订单', value: overview.paidOrders || 0, sub: `${overview.paidUsers || 0} 位买家`, tone: 'gold' },
    { label: '拼团成功订单', value: overview.teamSuccessOrders || 0, sub: `${overview.teamSuccessRate || 0}% 成团率`, tone: 'green' },
    { label: '已发货订单', value: overview.deliveredOrders || 0, tone: 'blue' },
    { label: '实时详情浏览', value: overview.viewPv || 0, sub: `UV ${overview.viewUv || 0}`, tone: 'violet' },
    { label: '锁单转支付', value: `${overview.payConversionRate || 0}%`, sub: `${overview.lockOrders || 0} 个真实锁单`, tone: 'red' },
  ]

  return (
    <div className="dashboard-page sub-page">
      <PageHeader
        title="经营分析中心"
        right={(
          <span className="dashboard-auto">
            实时刷新
            <Switch checked={autoRefresh} onChange={setAutoRefresh} />
          </span>
        )}
      />

      <main className="dashboard-shell">
        <section className="dashboard-hero">
          <div>
            <span className="dashboard-eyebrow">{role === 'ADMIN' ? 'PLATFORM OPERATIONS' : 'MERCHANT INSIGHTS'}</span>
            <h1>{data?.scopeName || (role === 'ADMIN' ? '全平台经营概览' : '我的店铺经营概览')}</h1>
            <p>
              {role === 'ADMIN'
                ? '从平台下钻到商家、品类和商品，正式指标已排除 Mock 订单。'
                : '仅展示账号绑定商家和店铺，可继续下钻到品类与具体商品。'}
            </p>
          </div>
          <div className="dashboard-live"><i /> REAL DATA · {data?.endDate || dateRange.endDate}</div>
        </section>

        <section className="dashboard-filterbar" aria-label="经营数据筛选">
          <div className="dashboard-range">
            {DATE_RANGES.map(item => (
              <button
                key={item.value}
                className={rangeDays === item.value ? 'active' : ''}
                onClick={() => setRangeDays(item.value)}
              >
                {item.label}
              </button>
            ))}
          </div>
          {role === 'ADMIN' && merchants.length > 0 && (
            <select value={merchantId} onChange={event => {
              setMerchantId(event.target.value)
              setCategoryId('')
              setSpuId('')
            }}>
              <option value="">全部商家</option>
              {merchants.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
            </select>
          )}
          <select value={categoryId} onChange={event => selectCategory(event.target.value)}>
            <option value="">全部品类</option>
            {categories.map(item => (
              <option key={item.categoryId} value={item.categoryId}>{item.dimensionName}</option>
            ))}
          </select>
          <select value={spuId} onChange={event => setSpuId(event.target.value)}>
            <option value="">全部商品</option>
            {products.map(item => (
              <option key={item.spuId} value={item.spuId}>{item.dimensionName}</option>
            ))}
          </select>
          <Button size="small" onClick={() => loadData()}>刷新数据</Button>
        </section>

        {loading ? (
          <section className="dashboard-loading"><Skeleton rows={10} animated /></section>
        ) : !data ? (
          <Empty description="暂无经营数据，请重新登录或稍后重试" />
        ) : (
          <>
            <section className="dashboard-kpis">
              {kpis.map(item => (
                <article className={`dashboard-kpi tone-${item.tone}`} key={item.label}>
                  <span>{item.label}</span>
                  <strong>{item.value}</strong>
                  <small>{item.sub || `${data.startDate} — ${data.endDate}`}</small>
                </article>
              ))}
            </section>

            <section className="dashboard-panels">
              <article className="dashboard-panel funnel-panel">
                <header><h2>交易漏斗</h2><span>真实订单口径</span></header>
                {[
                  ['锁单', overview.lockOrders || 0, 100],
                  ['支付', overview.paidOrders || 0, overview.payConversionRate || 0],
                  ['成团', overview.teamSuccessOrders || 0, overview.teamSuccessRate || 0],
                  ['发货', overview.deliveredOrders || 0,
                    overview.teamSuccessOrders ? Math.round(overview.deliveredOrders * 10000 / overview.teamSuccessOrders) / 100 : 0],
                ].map(([label, value, percent]) => (
                  <div className="dashboard-funnel-row" key={label}>
                    <div><span>{label}</span><strong>{value}</strong><em>{percent}%</em></div>
                    <div className="dashboard-track"><i style={{ width: `${Math.min(percent, 100)}%` }} /></div>
                  </div>
                ))}
              </article>

              <article className="dashboard-panel category-panel">
                <header><h2>品类贡献</h2><span>点击品类继续下钻</span></header>
                {categories.length === 0 ? <Empty description="该范围暂无真实订单" /> : (
                  <div className="category-ranking">
                    {categories.slice(0, 8).map((item, index) => {
                      const max = Number(categories[0]?.gmv || 1)
                      const width = Math.max(4, Number(item.gmv || 0) / max * 100)
                      return (
                        <button key={item.categoryId} onClick={() => selectCategory(String(item.categoryId))}>
                          <b>{String(index + 1).padStart(2, '0')}</b>
                          <span>{item.dimensionName}</span>
                          <div><i style={{ width: `${width}%` }} /></div>
                          <strong>{money(item.gmv)}</strong>
                        </button>
                      )
                    })}
                  </div>
                )}
              </article>
            </section>

            <section className="dashboard-panel product-panel">
              <header>
                <div><h2>商品经营明细</h2><span>支持平台、商家、品类与具体 SPU 下钻</span></div>
                <strong>{products.length} 个有真实交易的商品</strong>
              </header>
              {products.length === 0 ? <Empty description="当前筛选范围暂无真实商品交易" /> : (
                <div className="dashboard-table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>商品</th><th>浏览</th><th>锁单</th><th>支付</th>
                        <th>GMV</th><th>支付转化</th><th>成团率</th><th>发货</th>
                      </tr>
                    </thead>
                    <tbody>
                      {products.map(item => (
                        <tr key={item.spuId} onClick={() => setSpuId(String(item.spuId))}>
                          <td><strong>{item.dimensionName}</strong><small>SPU {item.spuId}</small></td>
                          <td>{item.viewPv || 0}</td>
                          <td>{item.lockOrders || 0}</td>
                          <td>{item.paidOrders || 0}</td>
                          <td className="money">{money(item.gmv)}</td>
                          <td>{item.payConversionRate || 0}%</td>
                          <td>{item.teamSuccessRate || 0}%</td>
                          <td>{item.deliveredOrders || 0}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  )
}

export default DashboardPage
