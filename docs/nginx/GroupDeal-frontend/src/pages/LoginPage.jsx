/**
 * LoginPage.jsx - 登录/注册页
 *
 * NutUI 表单组件 + 登录/注册切换，成功后跳回来源页
 */
import React, { useState } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import { Button, Input, Tabs, TabPane, Toast } from '@nutui/nutui-react'
import { login as saveLogin } from '../utils/auth.js'
import { loginApi, registerApi } from '../api/auth.js'
import './LoginPage.css'

function LoginPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [nickname, setNickname] = useState('')
  const [loading, setLoading] = useState(false)
  const [mode, setMode] = useState('login')

  const navigate = useNavigate()
  const location = useLocation()
  const from = location.state?.from || '/'

  const handleSubmit = async () => {
    if (!username.trim()) {
      Toast.show({ content: '请输入用户名' })
      return
    }
    if (!password.trim()) {
      Toast.show({ content: '请输入密码' })
      return
    }
    if (password.length < 3) {
      Toast.show({ content: '密码至少3位' })
      return
    }

    setLoading(true)
    try {
      if (mode === 'register') {
        const result = await registerApi(username.trim(), password, nickname.trim())
        saveLogin(result.userId, password, result.role || 'USER', result.nickname || '', result.sessionToken || '')
        Toast.show({ content: '注册成功，已自动登录' })
      } else {
        const result = await loginApi(username.trim(), password)
        saveLogin(result.userId, password, result.role || 'USER', result.nickname || '', result.sessionToken || '')
        Toast.show({ content: `欢迎回来，${result.nickname || result.userId}` })
      }
      navigate(from, { replace: true })
    } catch (err) {
      Toast.show({ content: err.message || (mode === 'register' ? '注册失败' : '登录失败') })
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-header">
        <div className="login-logo">🛍️</div>
        <h1 className="login-brand">乐拼商城</h1>
        <p className="login-slogan">乐拼一下，好价到家</p>
      </div>

      <div className="login-card">
        <Tabs
          value={mode}
          activeType="line"
          onChange={(val) => setMode(val)}
        >
          <TabPane title="登录" value="login" />
          <TabPane title="注册" value="register" />
        </Tabs>

        <div className="login-tips">
          <p>🎉 新人注册立享拼团资格，好价好物天天有</p>
          <p>👥 喊好友一起拼，冲刺拼团榜赢好礼</p>
          <p>⚡ 每日签到抽奖，积分好券拿到手</p>
        </div>

        <div className="login-form">
          <Input
            className="login-input"
            placeholder="用户名"
            value={username}
            maxLength={20}
            onChange={(val) => setUsername(val)}
          />
          <Input
            className="login-input"
            type="password"
            placeholder="密码"
            value={password}
            maxLength={20}
            onChange={(val) => setPassword(val)}
          />
          {mode === 'register' && (
            <Input
              className="login-input"
              placeholder="昵称（可选）"
              value={nickname}
              maxLength={20}
              onChange={(val) => setNickname(val)}
            />
          )}

          <Button
            block
            type="primary"
            size="large"
            loading={loading}
            onClick={handleSubmit}
          >
            {mode === 'register' ? '注册并登录' : '登 录'}
          </Button>
        </div>

      </div>
    </div>
  )
}

export default LoginPage
