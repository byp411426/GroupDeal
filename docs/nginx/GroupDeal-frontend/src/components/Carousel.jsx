/**
 * Carousel.jsx - 商品图片轮播图组件
 *
 * 功能：
 * 1. 展示多张商品图片，支持自动轮播（每 3 秒切换一张）
 * 2. 支持左右滑动手势切换（触摸事件）
 * 3. 底部圆点指示器，显示当前是第几张
 * 4. 点击圆点可直接跳转到对应图片
 *
 * 技术要点：
 * - useState：管理当前显示的图片索引
 * - useEffect：设置/清除自动轮播定时器
 * - useRef：记录触摸起始位置，用于判断滑动方向
 * - CSS transform + transition：实现平滑的滑动动画
 */
import React, { useState, useEffect, useRef } from 'react'
import './Carousel.css'

/**
 * Carousel 组件
 * @param {Array} images - 图片数组，每项为 { src: '图片路径', alt: '图片描述' }
 * @param {number} interval - 自动轮播间隔（毫秒），默认 3000ms
 */
function Carousel({ images = [], interval = 3000 }) {
  // 当前显示的图片索引（从 0 开始）
  const [currentIndex, setCurrentIndex] = useState(0)

  // 记录触摸开始时的 X 坐标，用于判断左滑还是右滑
  const touchStartX = useRef(0)

  // 是否暂停自动轮播（用户手动操作时暂停）
  const [isPaused, setIsPaused] = useState(false)

  /**
   * useEffect：设置自动轮播定时器
   * 依赖项 [currentIndex, isPaused, images.length]：
   * 每次这些值变化时，清除旧定时器并重新设置新定时器
   */
  useEffect(() => {
    if (isPaused || images.length <= 1) return

    // setInterval 每隔 interval 毫秒自动切换到下一张
    const timer = setInterval(() => {
      // 使用函数式更新，避免闭包陷阱（拿到最新的 prev 值）
      setCurrentIndex(prev => (prev + 1) % images.length)
    }, interval)

    // 清理函数：组件卸载或依赖项变化时，清除定时器防止内存泄漏
    return () => clearInterval(timer)
  }, [isPaused, images.length, interval])

  /** 切换到上一张图片 */
  const goPrev = () => {
    setCurrentIndex(prev => (prev - 1 + images.length) % images.length)
  }

  /** 切换到下一张图片 */
  const goNext = () => {
    setCurrentIndex(prev => (prev + 1) % images.length)
  }

  /**
   * 触摸开始：记录起始 X 坐标，并暂停自动轮播
   * @param {TouchEvent} e - 触摸事件对象
   */
  const handleTouchStart = (e) => {
    touchStartX.current = e.touches[0].clientX
    setIsPaused(true)
  }

  /**
   * 触摸结束：根据滑动距离判断方向，切换图片，恢复自动轮播
   * @param {TouchEvent} e - 触摸事件对象
   */
  const handleTouchEnd = (e) => {
    const deltaX = e.changedTouches[0].clientX - touchStartX.current
    // 滑动距离超过 50px 才触发切换，避免误触
    if (deltaX > 50) goPrev()
    else if (deltaX < -50) goNext()
    setIsPaused(false)
  }

  if (images.length === 0) return null

  return (
    <div
      className="carousel"
      onTouchStart={handleTouchStart}
      onTouchEnd={handleTouchEnd}
    >
      {/* 图片轨道：通过 translateX 实现滑动效果 */}
      <div
        className="carousel-track"
        style={{
          // 轨道总宽度 = 图片数量 × 100%，动态计算支持任意数量图片
          width: `${images.length * 100}%`,
          transform: `translateX(-${currentIndex * (100 / images.length)}%)`,
          transition: 'transform 0.4s ease-in-out'
        }}
      >
        {images.map((img, index) => (
          // 每张图片宽度 = 轨道宽度 / 图片数量 = 100% / images.length
          <div key={index} className="carousel-slide" style={{ width: `${100 / images.length}%` }}>
            <img src={img.src} alt={img.alt} className="carousel-img" />
          </div>
        ))}
      </div>

      {/* 底部圆点指示器 */}
      <div className="carousel-dots">
        {images.map((_, index) => (
          <span
            key={index}
            className={`carousel-dot ${index === currentIndex ? 'active' : ''}`}
            onClick={() => setCurrentIndex(index)}
          />
        ))}
      </div>
    </div>
  )
}

export default Carousel
