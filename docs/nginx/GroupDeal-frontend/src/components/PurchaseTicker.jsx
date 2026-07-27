/**
 * PurchaseTicker.jsx - 实时购买通知浮窗
 *
 * 功能：
 * 模拟电商平台常见的"XX 刚刚购买了此商品"实时通知效果。
 * 每隔 4 秒从消息列表中取一条，以滑入动画显示在左下角，
 * 停留 2.5 秒后滑出消失。
 *
 * 实现原理：
 * - useState 管理当前显示的消息和可见状态
 * - useEffect + setInterval 定时切换消息
 * - CSS animation：slide-in（从左滑入）→ 停留 → slide-out（向左滑出）
 *   通过 visible 状态切换 CSS class 实现
 */
import React, { useState, useEffect, useRef } from 'react'
import './PurchaseTicker.css'

/** 模拟的最近购买记录 */
const PURCHASE_MESSAGES = [
  { user: '小明同学', action: '刚刚开团购买了', time: '1秒前' },
  { user: '张**', action: '加入了拼团', time: '28秒前' },
  { user: '李同学', action: '刚刚开团购买了', time: '1分钟前' },
  { user: '王**', action: '加入了拼团', time: '2分钟前' },
  { user: '赵小姐', action: '刚刚开团购买了', time: '3分钟前' },
  { user: '陈**', action: '加入了拼团', time: '5分钟前' },
  { user: '刘同学', action: '刚刚开团购买了', time: '8分钟前' },
  { user: '孙**', action: '加入了拼团', time: '10分钟前' },
]

function PurchaseTicker() {
  // 当前显示的消息索引
  const [index, setIndex] = useState(0)
  // 控制动画：true = 显示（滑入），false = 隐藏（滑出）
  const [visible, setVisible] = useState(true)
  const timerRef = useRef(null)

  useEffect(() => {
    // 每 4 秒切换一条消息
    timerRef.current = setInterval(() => {
      // 先触发滑出动画
      setVisible(false)

      // 0.4 秒后（滑出动画结束）切换到下一条，再触发滑入
      setTimeout(() => {
        setIndex(prev => (prev + 1) % PURCHASE_MESSAGES.length)
        setVisible(true)
      }, 400)
    }, 4000)

    return () => clearInterval(timerRef.current)
  }, [])

  const msg = PURCHASE_MESSAGES[index]

  return (
    <div className={`purchase-ticker ${visible ? 'ticker-in' : 'ticker-out'}`}>
      {/* 用户头像（随机 emoji） */}
      <span className="ticker-avatar">
        {['🧑', '👩', '👨', '🧒', '👴'][index % 5]}
      </span>
      <div className="ticker-content">
        {/* 用户名：加粗 */}
        <span className="ticker-user">{msg.user}</span>
        {/* 行为描述 */}
        <span className="ticker-action">{msg.action}</span>
        {/* 时间 */}
        <span className="ticker-time">{msg.time}</span>
      </div>
    </div>
  )
}

export default PurchaseTicker
