import React, { useCallback, useEffect, useState } from 'react'
import { Button, Collapse, CollapseItem, Empty, Input, Skeleton, Tag, Toast } from '@nutui/nutui-react'
import PageHeader from '../components/PageHeader.jsx'
import { queryRiskLogs, riskCheck } from '../api/risk.js'
import { getCurrentUser } from '../utils/auth.js'
import './RiskLogsPage.css'

const LEVEL_TYPE = {
  PASS: 'success',
  LOW: 'success',
  MEDIUM: 'warning',
  HIGH: 'danger',
  BLOCK: 'danger',
}

function RiskLogsPage() {
  const currentUser = getCurrentUser()
  const userId = currentUser?.username

  const [logs, setLogs] = useState([])
  const [loading, setLoading] = useState(true)
  const [testUserId, setTestUserId] = useState('')
  const [testAction, setTestAction] = useState('LOCK')
  const [checking, setChecking] = useState(false)
  const [checkResult, setCheckResult] = useState(null)

  const loadLogs = useCallback(async () => {
    if (!userId) return
    setLoading(true)
    try {
      const data = await queryRiskLogs(userId, 50)
      setLogs(data || [])
    } catch (e) {
      Toast.show({ content: e.message || '风控日志加载失败' })
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    setTestUserId(userId || '')
    loadLogs()
  }, [userId, loadLogs])

  const handleCheck = async () => {
    if (!testUserId.trim()) {
      Toast.show({ content: '请输入测试用户ID' })
      return
    }
    setChecking(true)
    setCheckResult(null)
    try {
      const result = await riskCheck({
        userId: testUserId.trim(),
        action: testAction.trim() || 'LOCK',
        source: 's01',
        channel: 'c01',
      })
      setCheckResult(result)
      loadLogs()
    } catch (e) {
      Toast.show({ content: e.message || '风控检查失败' })
    } finally {
      setChecking(false)
    }
  }

  const formatTime = (time) => {
    if (!time) return ''
    return new Date(time).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit' })
  }

  return (
    <div className="risk-page sub-page page-narrow">
      <PageHeader title="风控日志" right={<button className="risk-refresh" onClick={loadLogs}>刷新</button>} />

      <section className="risk-test-card">
        <Collapse defaultActiveName={[]}>
          <CollapseItem name="test" title="风控检查测试">
        <div className="risk-test-form">
          <Input
            placeholder="用户ID"
            value={testUserId}
            maxLength={20}
            onChange={(val) => setTestUserId(val)}
          />
          <Input
            placeholder="行为类型，如 LOCK / SETTLEMENT / ASSIST"
            value={testAction}
            maxLength={20}
            onChange={(val) => setTestAction(val)}
          />
          <Button block type="primary" loading={checking} onClick={handleCheck}>
            发起检查
          </Button>
        </div>
        {checkResult && (
          <div className={`risk-test-result ${checkResult.passed ? 'pass' : 'block'}`}>
            <div className="risk-test-result-head">
              <Tag type={checkResult.passed ? 'success' : 'danger'}>
                {checkResult.passed ? '放行' : '拦截'}
              </Tag>
              <span className="risk-test-level">风险等级：{checkResult.riskLevel || '-'}</span>
            </div>
            {checkResult.riskDesc && <p className="risk-test-desc">{checkResult.riskDesc}</p>}
          </div>
        )}
          </CollapseItem>
        </Collapse>
      </section>

      {loading ? (
        <div className="risk-skeleton"><Skeleton rows={5} animated /></div>
      ) : logs.length === 0 ? (
        <Empty description="暂无风控日志，发起一次检查试试" />
      ) : (
        <ul className="risk-list">
          {logs.map(log => {
            const blocked = log.riskLevel && log.riskLevel !== 'PASS' && log.riskLevel !== 'LOW'
            return (
              <li key={log.logId} className="risk-item">
                <div className="risk-item-head">
                  <Tag type={LEVEL_TYPE[log.riskLevel] || (blocked ? 'danger' : 'success')}>
                    {blocked ? '拦截' : '放行'}
                  </Tag>
                  <span className="risk-item-action">{log.action}</span>
                  <span className="risk-item-time">{formatTime(log.createTime)}</span>
                </div>
                <div className="risk-item-body">
                  {log.riskType && <span className="risk-item-tag">类型：{log.riskType}</span>}
                  {log.riskLevel && <span className="risk-item-tag">等级：{log.riskLevel}</span>}
                  {log.clientIp && <span className="risk-item-tag">IP：{log.clientIp}</span>}
                </div>
                {log.riskDesc && <p className="risk-item-desc">{log.riskDesc}</p>}
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}

export default RiskLogsPage
