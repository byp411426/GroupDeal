/**
 * PageHeader.jsx - 二级页顶部导航栏
 *
 * 左侧返回按钮 + 中间标题 + 右侧自定义内容
 */
import React from 'react'
import { useNavigate } from 'react-router-dom'
import { NavBar } from '@nutui/nutui-react'
import './PageHeader.css'

function PageHeader({ title, right, onBack }) {
  const navigate = useNavigate()

  return (
    <div className="page-header">
      <NavBar
        back={<span className="page-header-back">‹ 返回</span>}
        right={right}
        onBackClick={() => (onBack ? onBack() : navigate(-1))}
      >
        <span className="page-header-title">{title}</span>
      </NavBar>
    </div>
  )
}

export default PageHeader
