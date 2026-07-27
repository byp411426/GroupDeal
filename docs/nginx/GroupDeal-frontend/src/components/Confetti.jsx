/**
 * Confetti.jsx - 支付成功彩带庆祝动画
 *
 * 实现原理：
 * 纯 CSS + React，不依赖任何第三方库。
 * 创建 N 个彩色小方块/圆形，通过 CSS keyframe 动画让它们从屏幕顶部
 * 以不同速度、角度、延迟飘落，模拟彩带效果。
 *
 * Props：
 * @param {boolean} active - 是否激活动画
 * @param {Function} onDone - 动画结束后的回调（用于清理状态）
 */
import React, { useEffect, useRef } from 'react'
import './Confetti.css'

// 彩带颜色池
const COLORS = ['#ff6b6b', '#ffd93d', '#6bcb77', '#4d96ff', '#ff922b', '#cc5de8', '#f06595']
// 彩带形状：square（方形）或 circle（圆形）
const SHAPES = ['square', 'circle', 'rect']

/**
 * 生成单个彩带片的随机属性
 * @param {number} i - 索引，用于保证分布均匀
 */
function randomPiece(i, total) {
  return {
    id: i,
    color: COLORS[i % COLORS.length],
    shape: SHAPES[i % SHAPES.length],
    // 水平位置：均匀分布 + 随机偏移，避免全部堆在一起
    left: (i / total) * 100 + (Math.random() - 0.5) * 10,
    // 动画延迟：0~1.5秒随机，让彩带不同时落下
    delay: Math.random() * 1.5,
    // 动画时长：2~4秒随机
    duration: 2 + Math.random() * 2,
    // 大小：6~14px 随机
    size: 6 + Math.random() * 8,
    // 初始旋转角度
    rotate: Math.random() * 360,
    // 水平漂移方向：-1 或 1
    drift: Math.random() > 0.5 ? 1 : -1,
  }
}

function Confetti({ active, onDone }) {
  const timerRef = useRef(null)

  // active 变为 true 时，4秒后自动触发 onDone 清理
  useEffect(() => {
    if (active) {
      timerRef.current = setTimeout(() => {
        onDone && onDone()
      }, 4000)
    }
    return () => clearTimeout(timerRef.current)
  }, [active])

  if (!active) return null

  const total = 60
  const pieces = Array.from({ length: total }, (_, i) => randomPiece(i, total))

  return (
    // 全屏覆盖层，pointer-events: none 不阻挡用户操作
    <div className="confetti-overlay">
      {pieces.map(p => (
        <div
          key={p.id}
          className={`confetti-piece ${p.shape}`}
          style={{
            left: `${p.left}%`,
            backgroundColor: p.color,
            width: `${p.size}px`,
            height: p.shape === 'rect' ? `${p.size * 2}px` : `${p.size}px`,
            animationDelay: `${p.delay}s`,
            animationDuration: `${p.duration}s`,
            '--drift': p.drift,  // CSS 自定义属性，传给 keyframe 使用
            transform: `rotate(${p.rotate}deg)`,
          }}
        />
      ))}
    </div>
  )
}

export default Confetti
