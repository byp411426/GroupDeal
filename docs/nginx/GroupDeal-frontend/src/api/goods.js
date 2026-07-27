/**
 * goods.js - 商品中心 API（新 SPU/SKU 模型）
 *
 * 端点：/api/v1/goods/*
 * 与 legacy /api/v1/gbm/* 区分：新 API 返回 spuId + skuCode，
 * skuCode 即 legacy goodsId，用于桥接拼团链路。
 */

const GOODS_API_BASE = '/api/v1/goods'

/**
 * 安全 JSON 解析：防止后端返回空 body 时 res.json() 抛 "Unexpected end of JSON input"
 */
async function safeJson(res) {
  const text = await res.text()
  if (!text) throw new Error('服务器响应为空，请稍后重试')
  try {
    return JSON.parse(text)
  } catch (e) {
    throw new Error('服务器响应格式异常，请稍后重试')
  }
}

/**
 * 分页查询上架商品列表
 * @param {number} page - 页码（从1开始）
 * @param {number} size - 每页条数
 * @returns {Promise<Array>} 商品列表
 */
export async function fetchGoodsList(page = 1, size = 20) {
  const res = await fetch(`${GOODS_API_BASE}/list?page=${page}&size=${size}`)
  const result = await safeJson(res)
  if (result.code === '0000') {
    return result.data || []
  }
  throw new Error(result.info || '查询商品列表失败')
}

/**
 * 按分类分页查询上架商品
 * @param {number} categoryId - 分类ID
 * @param {number} page - 页码
 * @param {number} size - 每页条数
 * @returns {Promise<Array>} 商品列表
 */
export async function fetchGoodsByCategory(categoryId, page = 1, size = 20) {
  const res = await fetch(`${GOODS_API_BASE}/list/category?categoryId=${categoryId}&page=${page}&size=${size}`)
  const result = await safeJson(res)
  if (result.code === '0000') {
    return result.data || []
  }
  throw new Error(result.info || '按分类查询失败')
}

export function buildGoodsSearchUrl(keyword, page = 1, size = 20) {
  const params = new URLSearchParams({
    keyword: String(keyword || '').trim(),
    page: String(page),
    size: String(size),
  })
  return `${GOODS_API_BASE}/search?${params.toString()}`
}

/**
 * 按名称、副标题或品牌搜索上架商品。
 * 后端优先查询 Elasticsearch；ES 不可用时自动降级到 MySQL。
 */
export async function searchGoods(keyword, page = 1, size = 20) {
  const normalized = String(keyword || '').trim()
  if (!normalized) return []

  const res = await fetch(buildGoodsSearchUrl(normalized, page, size))
  const result = await safeJson(res)
  if (result.code === '0000') {
    return result.data || []
  }
  throw new Error(result.info || '搜索商品失败')
}

/**
 * 查询商品详情（SPU + SKU + 图片 + 店铺 + 分类名）
 * @param {number} spuId - 商品SPU ID
 * @returns {Promise<object>} 商品详情
 */
export async function fetchGoodsDetail(spuId) {
  const res = await fetch(`${GOODS_API_BASE}/detail?spuId=${spuId}`)
  const result = await safeJson(res)
  if (result.code === '0000') {
    return result.data
  }
  if (result.code === 'E0001') {
    return null
  }
  throw new Error(result.info || '查询商品详情失败')
}

/**
 * 获取分类树
 * @returns {Promise<Array>} 分类树（一级含子分类）
 */
export async function fetchCategoryTree() {
  const res = await fetch(`${GOODS_API_BASE}/category_tree`)
  const result = await safeJson(res)
  if (result.code === '0000') {
    return result.data || []
  }
  throw new Error(result.info || '查询分类树失败')
}
