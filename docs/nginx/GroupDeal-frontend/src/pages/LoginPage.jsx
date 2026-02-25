/**
 * LoginPage.jsx - 登录页面组件
 *
 * 功能：
 * 1. 展示营销话术，吸引用户登录参与拼团
 * 2. 提供用户名/密码输入框
 * 3. 支持登录和注册功能
 * 4. 登录成功后跳转回商品详情页（或来源页）
 */
import React, { useState } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import { login as saveLogin } from '../utils/auth.js'
import { loginApi, registerApi } from '../api/auth.js'
import './LoginPage.css'

function LoginPage() {
  // 表单状态：用户名和密码
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [nickname, setNickname] = useState('')
  // 错误提示信息
  const [error, setError] = useState('')
  // 加载状态：防止重复提交
  const [loading, setLoading] = useState(false)
  // 是否为注册模式
  const [isRegister, setIsRegister] = useState(false)

  // useNavigate：获取导航函数，用于跳转页面
  const navigate = useNavigate()
  // useLocation：获取当前路由信息，state 中可能包含来源页路径
  const location = useLocation()

  // 登录成功后跳转的目标页面（默认回首页）
  const from = location.state?.from || '/'

  /**
   * 处理登录表单提交
   */
  const handleSubmit = async (e) => {
    e.preventDefault()

    // 前端基础校验
    if (!username.trim()) {
      setError('请输入用户名')
      return
    }
    if (!password.trim()) {
      setError('请输入密码')
      return
    }
    if (password.length < 3) {
      setError('密码至少3位')
      return
    }

    setLoading(true)
    setError('')

    try {
      if (isRegister) {
        // 注册
        const result = await registerApi(username.trim(), password, nickname.trim())
        // 注册成功后自动登录
        saveLogin(result.userId, password)
        navigate(from, { replace: true })
      } else {
        // 登录
        const result = await loginApi(username.trim(), password)
        saveLogin(result.userId, password)
        navigate(from, { replace: true })
      }
    } catch (err) {
      setError(err.message || (isRegister ? '注册失败' : '登录失败'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      {/* 顶部装饰区域 */}
      <div className="login-header">
        <div className="login-logo">🛍️</div>
        <h1 className="login-brand">小傅哥拼团</h1>
        <p className="login-slogan">拼着买，省更多！</p>
      </div>

      {/* 登录卡片 */}
      <div className="login-card">
        <h2 className="login-title">{isRegister ? '注册账号' : '欢迎登录'} - 小傅哥拼团</h2>

        {/* 营销话术区域 */}
        <div className="login-tips">
          <p>🎉 登录即可参与超值拼团活动</p>
          <p>👥 越多人拼，价格越低</p>
          <p>⚡ 限时特惠，先到先得</p>
        </div>

        {/* 登录/注册表单 */}
        <form className="login-form" onSubmit={handleSubmit}>
          {/* 用户名输入框 */}
          <div className="form-group">
            <input
              type="text"
              className="form-input"
              placeholder="用户名"
              value={username}
              onChange={e => setUsername(e.target.value)}
              maxLength={20}
            />
          </div>

          {/* 密码输入框 */}
          <div className="form-group">
            <input
              type="password"
              className="form-input"
              placeholder="密码"
              value={password}
              onChange={e => setPassword(e.target.value)}
              maxLength={20}
            />
          </div>

          {/* 昵称输入框（仅注册时显示） */}
          {isRegister && (
            <div className="form-group">
              <input
                type="text"
                className="form-input"
                placeholder="昵称（可选）"
                value={nickname}
                onChange={e => setNickname(e.target.value)}
                maxLength={20}
              />
            </div>
          )}

          {/* 错误提示 */}
          {error && <p className="form-error">{error}</p>}

          {/* 登录/注册按钮 */}
          <button
            type="submit"
            className="login-btn"
            disabled={loading}
          >
            {loading ? (isRegister ? '注册中...' : '登录中...') : (isRegister ? '注册' : '登录')}
          </button>
        </form>

        {/* 切换登录/注册 */}
        <p className="login-hint">
          {isRegister ? '已有账号？' : '没有账号？'}
          <span
            className="login-switch"
            onClick={() => {
              setIsRegister(!isRegister)
              setError('')
            }}
          >
            {isRegister ? '去登录' : '去注册'}
          </span>
        </p>

        <p className="login-hint">测试账号：xiaofuge / 123456</p>
      </div>
    </div>
  )
}

export default LoginPage
