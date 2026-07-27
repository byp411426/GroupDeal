import React, { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Dialog, Empty, Input, Popup, Skeleton, Toast } from '@nutui/nutui-react'
import PageHeader from '../components/PageHeader.jsx'
import { getCurrentUser, getUserRole } from '../utils/auth.js'
import './MerchantGoodsPage.css'

const GOODS_API = '/api/v1/goods'

const EMPTY_GOODS = {
  goodsName: '',
  brandName: '',
  categoryId: '',
  mainImage: '',
  description: '',
  originalPrice: '',
  groupPrice: '',
  stock: '',
}

function MerchantGoodsPage() {
  const navigate = useNavigate()
  const currentUser = getCurrentUser()
  const role = getUserRole()
  const userId = currentUser?.username

  const [goodsList, setGoodsList] = useState([])
  const [loading, setLoading] = useState(true)
  const [editItem, setEditItem] = useState(null)
  const [editPrice, setEditPrice] = useState('')
  const [editStock, setEditStock] = useState('')
  const [saving, setSaving] = useState(false)
  // 上传弹窗
  const [uploadVisible, setUploadVisible] = useState(false)
  const [newGoods, setNewGoods] = useState(EMPTY_GOODS)
  const [categories, setCategories] = useState([])
  // 图片上传
  const [imgUploading, setImgUploading] = useState(false)
  const [dragOver, setDragOver] = useState(false)
  const fileInputRef = useRef(null)

  // 加载商家商品列表（后端按角色过滤：商家只看自己，小二看全部）
  const loadGoods = useCallback(async () => {
    setLoading(true)
    try {
      const res = await fetch(`${GOODS_API}/merchant/list?userId=${userId}&page=1&size=50`)
      const result = await res.json()
      if (result.code === '0000') {
        setGoodsList(result.data || [])
      } else {
        Toast.show({ content: result.info || '加载商品失败' })
        setGoodsList([])
      }
    } catch (e) {
      Toast.show({ content: '加载商品失败' })
      setGoodsList([])
    } finally {
      setLoading(false)
    }
  }, [userId])

  // 加载分类树（上传商品时下拉选择用，取二级分类）
  const loadCategories = useCallback(async () => {
    try {
      const res = await fetch(`${GOODS_API}/category_tree`)
      const result = await res.json()
      if (result.code === '0000') {
        const flat = []
        for (const first of result.data || []) {
          for (const child of first.children || []) {
            flat.push({ id: child.categoryId, name: `${first.categoryName} / ${child.categoryName}` })
          }
        }
        setCategories(flat)
      }
    } catch (e) {
      // 分类加载失败不阻断上传，仅无法下拉选择
    }
  }, [])

  useEffect(() => {
    if (role !== 'MERCHANT' && role !== 'ADMIN') {
      Toast.show({ content: '无权限访问' })
      navigate('/mine', { replace: true })
      return
    }
    loadGoods()
    loadCategories()
  }, [role, navigate, loadGoods, loadCategories])

  // 上下架切换
  const handleToggleStatus = async (item) => {
    const newStatus = item.status === 'ON_SALE' ? 'OFF_SALE' : 'ON_SALE'
    try {
      const res = await fetch(`${GOODS_API}/merchant/status?userId=${userId}&spuId=${item.spuId}&status=${newStatus}`, { method: 'PUT' })
      const result = await res.json()
      if (result.code === '0000') {
        Toast.show({ content: newStatus === 'ON_SALE' ? '已上架' : '已下架' })
        loadGoods()
      } else {
        Toast.show({ content: result.info || '操作失败' })
      }
    } catch (e) {
      Toast.show({ content: '操作失败' })
    }
  }

  // 编辑价格/库存
  const handleEdit = (item) => {
    setEditItem(item)
    setEditPrice(String(item.groupPrice || ''))
    setEditStock('')
  }

  const handleSaveEdit = async () => {
    if (!editItem) return
    if (!editItem.defaultSkuId) {
      Toast.show({ content: '该商品缺少SKU，无法编辑' })
      return
    }
    setSaving(true)
    try {
      const res = await fetch(`${GOODS_API}/merchant/update_sku?userId=${userId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          skuId: editItem.defaultSkuId,
          groupPrice: parseFloat(editPrice) || 0,
          stock: parseInt(editStock) || 0,
        }),
      })
      const result = await res.json()
      if (result.code === '0000') {
        Toast.show({ content: '保存成功' })
        setEditItem(null)
        loadGoods()
      } else {
        Toast.show({ content: result.info || '保存失败' })
      }
    } catch (e) {
      Toast.show({ content: '保存失败' })
    } finally {
      setSaving(false)
    }
  }

  // ── 图片上传（点击/拖拽共用） ──
  const uploadImageFile = async (file) => {
    if (!file) return
    if (!/^image\//.test(file.type)) {
      Toast.show({ content: '请选择图片文件' })
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      Toast.show({ content: '图片不能超过5MB' })
      return
    }
    setImgUploading(true)
    try {
      const formData = new FormData()
      formData.append('file', file)
      const res = await fetch(`${GOODS_API}/upload`, { method: 'POST', body: formData })
      const result = await res.json()
      if (result.code === '0000') {
        setNewGoods(prev => ({ ...prev, mainImage: result.data }))
        Toast.show({ content: '图片上传成功' })
      } else {
        Toast.show({ content: result.info || '图片上传失败' })
      }
    } catch (e) {
      Toast.show({ content: '图片上传失败' })
    } finally {
      setImgUploading(false)
    }
  }

  const handleDrop = (e) => {
    e.preventDefault()
    setDragOver(false)
    uploadImageFile(e.dataTransfer.files?.[0])
  }

  // 上传商品
  const handleUpload = async () => {
    if (!newGoods.goodsName.trim()) {
      Toast.show({ content: '请输入商品名称' })
      return
    }
    if (!newGoods.categoryId) {
      Toast.show({ content: '请选择商品分类' })
      return
    }
    const groupPrice = parseFloat(newGoods.groupPrice)
    if (!groupPrice || groupPrice <= 0) {
      Toast.show({ content: '请输入正确的拼团价' })
      return
    }
    const originalPrice = parseFloat(newGoods.originalPrice) || groupPrice
    if (originalPrice < groupPrice) {
      Toast.show({ content: '原价不能低于拼团价' })
      return
    }
    setSaving(true)
    try {
      const res = await fetch(`${GOODS_API}/merchant/create?userId=${userId}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          goodsName: newGoods.goodsName.trim(),
          subTitle: newGoods.brandName ? `${newGoods.brandName} 精选好物` : '精选好物',
          brandName: newGoods.brandName || '其他品牌',
          categoryId: parseInt(newGoods.categoryId),
          mainImage: newGoods.mainImage || '',
          description: newGoods.description || '',
          originalPrice,
          groupPrice,
          stock: parseInt(newGoods.stock) || 0,
        }),
      })
      const result = await res.json()
      if (result.code === '0000') {
        Toast.show({ content: '上传成功' })
        setUploadVisible(false)
        setNewGoods(EMPTY_GOODS)
        loadGoods()
      } else {
        Toast.show({ content: result.info || '上传失败' })
      }
    } catch (e) {
      Toast.show({ content: '上传失败' })
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="merchant-goods-page sub-page page-wide">
      <PageHeader title="商品管理" />

      <div className="merchant-goods-header">
        <span className="merchant-goods-count">共 {goodsList.length} 件商品</span>
        <Button size="small" type="primary" onClick={() => setUploadVisible(true)}>
          + 上传商品
        </Button>
      </div>

      {loading ? (
        <div className="merchant-skeleton"><Skeleton rows={6} animated /></div>
      ) : goodsList.length === 0 ? (
        <Empty description="暂无商品，点击右上角上传第一件商品吧" />
      ) : (
        <div className="merchant-goods-list">
          {goodsList.map(item => (
            <div key={item.spuId} className={`merchant-goods-item ${item.status === 'OFF_SALE' ? 'is-off-sale' : ''}`}>
              <img
                className="merchant-goods-img"
                src={item.mainImage || ''}
                alt={item.goodsName}
                onError={(e) => { e.target.style.visibility = 'hidden' }}
              />
              <div className="merchant-goods-info">
                <h3 className="merchant-goods-name">
                  {item.status === 'OFF_SALE' && <span className="merchant-goods-status-tag">已下架</span>}
                  {item.goodsName}
                </h3>
                <p className="merchant-goods-sub">{item.subTitle || item.brandName}</p>
                <div className="merchant-goods-meta">
                  <span className="merchant-goods-price">拼团价 ¥{item.groupPrice ?? '-'}</span>
                  <span className="merchant-goods-sales">销量 {item.salesCount ?? 0}</span>
                </div>
              </div>
              <div className="merchant-goods-actions">
                <Button size="mini" onClick={() => handleEdit(item)}>编辑</Button>
                <Button
                  size="mini"
                  type={item.status === 'ON_SALE' ? 'danger' : 'primary'}
                  onClick={() => handleToggleStatus(item)}
                >
                  {item.status === 'ON_SALE' ? '下架' : '上架'}
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* 编辑弹窗 */}
      <Dialog
        visible={!!editItem}
        title="编辑商品"
        confirmText="保存"
        cancelText="取消"
        disableConfirmButton={saving}
        onConfirm={handleSaveEdit}
        onCancel={() => setEditItem(null)}
        onClose={() => setEditItem(null)}
        content={(
          <div className="merchant-edit-form">
            <p className="merchant-edit-title">{editItem?.goodsName}</p>
            <Input
              placeholder="拼团价格"
              value={editPrice}
              type="number"
              onChange={(val) => setEditPrice(val)}
            />
            <Input
              placeholder="库存数量"
              value={editStock}
              type="number"
              onChange={(val) => setEditStock(val)}
            />
          </div>
        )}
      />

      {/* 上传商品弹窗 */}
      <Popup
        visible={uploadVisible}
        round
        position="bottom"
        style={{ maxHeight: '88vh' }}
        onClose={() => setUploadVisible(false)}
      >
        <div className="upload-panel">
          <div className="upload-panel-header">
            <h3 className="upload-panel-title">上传商品</h3>
            <span className="upload-panel-close" onClick={() => setUploadVisible(false)}>✕</span>
          </div>

          <div className="upload-panel-body">
            {/* 图片：拖拽/点击上传 */}
            <div className="upload-field">
              <label className="upload-label">商品主图</label>
              <div
                className={`upload-dropzone ${dragOver ? 'is-drag-over' : ''} ${newGoods.mainImage ? 'has-image' : ''}`}
                onClick={() => !imgUploading && fileInputRef.current?.click()}
                onDragOver={(e) => { e.preventDefault(); setDragOver(true) }}
                onDragLeave={() => setDragOver(false)}
                onDrop={handleDrop}
              >
                {imgUploading ? (
                  <span className="upload-dropzone-hint">上传中…</span>
                ) : newGoods.mainImage ? (
                  <>
                    <img className="upload-preview" src={newGoods.mainImage} alt="商品主图" />
                    <span
                      className="upload-preview-remove"
                      onClick={(e) => { e.stopPropagation(); setNewGoods(prev => ({ ...prev, mainImage: '' })) }}
                    >✕</span>
                  </>
                ) : (
                  <>
                    <span className="upload-dropzone-icon">🖼️</span>
                    <span className="upload-dropzone-hint">点击或拖拽图片到此处上传</span>
                    <span className="upload-dropzone-sub">支持 jpg/png/gif/webp，不超过5MB</span>
                  </>
                )}
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  hidden
                  onChange={(e) => { uploadImageFile(e.target.files?.[0]); e.target.value = '' }}
                />
              </div>
            </div>

            <div className="upload-field">
              <label className="upload-label">商品名称 <em>*</em></label>
              <input
                className="upload-input"
                placeholder="请输入商品名称（50字以内）"
                maxLength={50}
                value={newGoods.goodsName}
                onChange={(e) => setNewGoods({ ...newGoods, goodsName: e.target.value })}
              />
            </div>

            <div className="upload-field-row">
              <div className="upload-field">
                <label className="upload-label">品牌名</label>
                <input
                  className="upload-input"
                  placeholder="选填"
                  maxLength={20}
                  value={newGoods.brandName}
                  onChange={(e) => setNewGoods({ ...newGoods, brandName: e.target.value })}
                />
              </div>
              <div className="upload-field">
                <label className="upload-label">商品分类 <em>*</em></label>
                <select
                  className="upload-input upload-select"
                  value={newGoods.categoryId}
                  onChange={(e) => setNewGoods({ ...newGoods, categoryId: e.target.value })}
                >
                  <option value="">请选择分类</option>
                  {categories.map(c => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="upload-field-row">
              <div className="upload-field">
                <label className="upload-label">原价（¥）</label>
                <input
                  className="upload-input"
                  placeholder="不填默认同拼团价"
                  type="number"
                  min="0"
                  value={newGoods.originalPrice}
                  onChange={(e) => setNewGoods({ ...newGoods, originalPrice: e.target.value })}
                />
              </div>
              <div className="upload-field">
                <label className="upload-label">拼团价（¥） <em>*</em></label>
                <input
                  className="upload-input"
                  placeholder="必填"
                  type="number"
                  min="0"
                  value={newGoods.groupPrice}
                  onChange={(e) => setNewGoods({ ...newGoods, groupPrice: e.target.value })}
                />
              </div>
              <div className="upload-field">
                <label className="upload-label">库存</label>
                <input
                  className="upload-input"
                  placeholder="默认0"
                  type="number"
                  min="0"
                  value={newGoods.stock}
                  onChange={(e) => setNewGoods({ ...newGoods, stock: e.target.value })}
                />
              </div>
            </div>

            <div className="upload-field">
              <label className="upload-label">商品描述</label>
              <textarea
                className="upload-input upload-textarea"
                placeholder="选填，介绍一下商品亮点（300字以内）"
                maxLength={300}
                rows={3}
                value={newGoods.description}
                onChange={(e) => setNewGoods({ ...newGoods, description: e.target.value })}
              />
            </div>
          </div>

          <div className="upload-panel-footer">
            <Button block onClick={() => setUploadVisible(false)}>取消</Button>
            <Button block type="primary" loading={saving} onClick={handleUpload}>确认上传</Button>
          </div>
        </div>
      </Popup>
    </div>
  )
}

export default MerchantGoodsPage
