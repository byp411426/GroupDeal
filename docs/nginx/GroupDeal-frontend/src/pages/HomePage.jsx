import React, { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Empty, Price, PullToRefresh, Skeleton, Tag } from '@nutui/nutui-react'
import { Close, Search } from '@nutui/icons-react'
import { fetchGoodsList, fetchGoodsByCategory, fetchCategoryTree, searchGoods } from '../api/goods.js'
import { queryGroupBuyMarketConfig } from '../api/product.js'
import { getCurrentUser } from '../utils/auth.js'
import './HomePage.css'

function HomePage() {
  const navigate = useNavigate()

  const [loading, setLoading] = useState(true)
  const [goodsList, setGoodsList] = useState([])
  const [categories, setCategories] = useState([])
  const [activeCategory, setActiveCategory] = useState(null) // null = 全部
  const [searchInput, setSearchInput] = useState('')
  const [searchKeyword, setSearchKeyword] = useState('')
  const [page, setPage] = useState(1)
  const [hasMore, setHasMore] = useState(true)
  const [marketPrices, setMarketPrices] = useState({})
  const requestSequence = useRef(0)
  const currentUser = getCurrentUser()
  const userId = currentUser?.username || 'xfg01'

  // 加载分类树
  useEffect(() => {
    fetchCategoryTree()
      .then(data => setCategories(data))
      .catch(err => console.error('加载分类树失败:', err))
  }, [])

  // 加载商品列表
  const loadGoods = useCallback(async (categoryId, pageNum = 1, keyword = '') => {
    const requestId = ++requestSequence.current
    setLoading(true)
    try {
      let data
      if (keyword) {
        data = await searchGoods(keyword, pageNum, 20)
      } else if (categoryId) {
        data = await fetchGoodsByCategory(categoryId, pageNum, 20)
      } else {
        data = await fetchGoodsList(pageNum, 20)
      }
      if (requestId !== requestSequence.current) return
      if (pageNum === 1) {
        setGoodsList(data)
      } else {
        setGoodsList(prev => [...prev, ...data])
      }
      setHasMore(data.length >= 20)
      setPage(pageNum)
    } catch (error) {
      if (requestId !== requestSequence.current) return
      console.error('加载商品失败:', error)
      if (pageNum === 1) setGoodsList([])
    } finally {
      if (requestId === requestSequence.current) setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadGoods(activeCategory, 1, searchKeyword)
  }, [activeCategory, searchKeyword, loadGoods])

  // 列表价格必须与详情/下单使用同一个营销试算源，避免商品中心缓存价与实付价不一致。
  useEffect(() => {
    let disposed = false
    if (goodsList.length === 0) {
      setMarketPrices({})
      return undefined
    }

    setMarketPrices({})
    goodsList.forEach(async item => {
      try {
        const market = await queryGroupBuyMarketConfig(userId, String(item.spuId))
        const teamPrices = (market?.teamList || [])
          .map(team => Number(team.payPrice))
          .filter(price => Number.isFinite(price) && price > 0)
        const price = teamPrices.length > 0
          ? Math.min(...teamPrices)
          : Number(market?.goods?.payPrice)
        if (!disposed && Number.isFinite(price) && price > 0) {
          setMarketPrices(previous => ({ ...previous, [String(item.spuId)]: price }))
        }
      } catch (error) {
        // 单个商品试算失败不阻断其余商品价格更新，保留商品中心兜底价。
      }
    })

    return () => {
      disposed = true
    }
  }, [goodsList, userId])

  // 切换分类
  const handleCategoryChange = (categoryId) => {
    setSearchInput('')
    setSearchKeyword('')
    setActiveCategory(categoryId)
  }

  const handleSearch = (event) => {
    event.preventDefault()
    const keyword = searchInput.trim()
    if (!keyword) {
      clearSearch()
      return
    }
    setActiveCategory(null)
    if (keyword === searchKeyword) {
      loadGoods(null, 1, keyword)
    } else {
      setSearchKeyword(keyword)
    }
  }

  const clearSearch = () => {
    setSearchInput('')
    if (searchKeyword) {
      setSearchKeyword('')
    } else {
      loadGoods(activeCategory, 1, '')
    }
  }

  // 加载更多
  const loadMore = () => {
    if (!loading && hasMore) {
      loadGoods(activeCategory, page + 1, searchKeyword)
    }
  }

  // 今日推荐：取 recommendWeight > 0 的前10条
  const recommendItems = goodsList.filter(g => g.recommendWeight > 0).slice(0, 10)
  const recommendScrollRef = useRef(null)

  // 自动轮播：每5秒滚动一整屏（自适应一屏能放几个）
  useEffect(() => {
    const el = recommendScrollRef.current
    if (!el || recommendItems.length <= 6) return
    const timer = setInterval(() => {
      const itemWidth = 132 // 120px img + 12px gap
      const visibleCount = Math.floor(el.clientWidth / itemWidth) || 6
      const scrollStep = visibleCount * itemWidth
      const maxScroll = el.scrollWidth - el.clientWidth
      if (el.scrollLeft >= maxScroll - 10) {
        el.scrollTo({ left: 0, behavior: 'smooth' })
      } else {
        el.scrollBy({ left: scrollStep, behavior: 'smooth' })
      }
    }, 5000)
    return () => clearInterval(timer)
  }, [recommendItems.length])

  return (
    <div className="home-page tab-page page-wide">
      <header className="home-header">
        <div className="home-header-text">
          <h1 className="home-title">乐拼商城</h1>
          <p className="home-subtitle">好物一起拼 · 好价天天有</p>
        </div>
        <div className="home-header-badge">🔥 拼团专区</div>
      </header>

      <section className="search-strip">
        <form className="goods-search" role="search" onSubmit={handleSearch}>
          <div className="goods-search-field">
            <Search className="goods-search-icon" aria-hidden="true" />
            <input
              value={searchInput}
              onChange={event => setSearchInput(event.target.value)}
              className="goods-search-input"
              type="search"
              inputMode="search"
              enterKeyHint="search"
              placeholder="搜商品、品牌或型号"
              aria-label="搜索商品、品牌或型号"
            />
            {searchInput && (
              <button className="goods-search-clear" type="button" onClick={clearSearch} aria-label="清空搜索">
                <Close size={16} aria-hidden="true" />
              </button>
            )}
          </div>
          <button className="goods-search-submit" type="submit">搜索</button>
        </form>

        {searchKeyword && (
          <div className="search-summary" aria-live="polite">
            <span>“{searchKeyword}”</span>
            <span>{loading ? '正在搜索…' : `找到 ${goodsList.length}${hasMore ? '+' : ''} 件商品`}</span>
          </div>
        )}
      </section>

      {/* 分类筛选条 */}
      {categories.length > 0 && !searchKeyword && (
        <div className="category-bar">
          <button
            className={`category-chip ${activeCategory === null ? 'active' : ''}`}
            onClick={() => handleCategoryChange(null)}
          >
            全部
          </button>
          {categories.map(cat => (
            <button
              key={cat.categoryId}
              className={`category-chip ${activeCategory === cat.categoryId ? 'active' : ''}`}
              onClick={() => handleCategoryChange(cat.categoryId)}
            >
              {cat.categoryName}
            </button>
          ))}
        </div>
      )}
      
      {/* 今日推荐横滚条 */}
      {recommendItems.length > 0 && activeCategory === null && !searchKeyword && (
        <div className="recommend-section">
          <div className="recommend-header">
            <span>🔥 今日推荐</span>
            <span className="recommend-more" onClick={() => {}}>查看更多 ›</span>
          </div>
          <div className="recommend-scroll" ref={recommendScrollRef}>
            {recommendItems.map(item => (
              <div key={item.spuId} className="recommend-item" onClick={() => navigate(`/product/${item.spuId}`)}>
                {item.mainImage ? (
                  <img src={item.mainImage} alt={item.goodsName} className="recommend-img" loading="lazy" />
                ) : (
                  <div className="recommend-img recommend-img-placeholder">{item.goodsName?.slice(0, 1)}</div>
                )}
                <span className="recommend-price">¥{marketPrices[item.spuId] ?? item.groupPrice ?? '?'}</span>
              </div>
            ))}
          </div>
        </div>
      )}
      
      <PullToRefresh
        onRefresh={() => loadGoods(activeCategory, 1, searchKeyword)}
        pullingText="下拉刷新"
        canReleaseText="松开刷新"
        refreshingText="加载中..."
        completeText="刷新完成"
      >
        {loading && page === 1 ? (
          <div className="home-skeleton">
            <Skeleton rows={4} animated />
          </div>
        ) : goodsList.length === 0 && searchKeyword ? (
          <div className="search-empty">
            <span className="search-empty-icon" aria-hidden="true"><Search size={24} /></span>
            <h2>暂时没有匹配的商品</h2>
            <p>试试减少关键词，或换一个品牌、型号搜索</p>
            <button type="button" onClick={clearSearch}>查看全部商品</button>
          </div>
        ) : goodsList.length === 0 ? (
          <Empty description="暂无商品" />
        ) : (
          <section className="goods-grid">
            {goodsList.map(item => {
              // skuCode 即 legacy goodsId，用于桥接拼团
              const legacyGoodsId = String(item.spuId)
              return (
                <article
                  key={item.spuId}
                  className="goods-card"
                  onClick={() => navigate(`/product/${legacyGoodsId}`)}
                >
                  <div className="goods-cover-wrap">
                    {item.mainImage ? (
                      <img src={item.mainImage} alt={item.goodsName} className="goods-cover" loading="lazy" />
                    ) : (
                      <div className="goods-cover-placeholder">{item.goodsName?.slice(0, 2)}</div>
                    )}
                    {item.brandName && (
                      <Tag className="goods-tag" type="primary">{item.brandName}</Tag>
                    )}
                  </div>
                  <h2 className="goods-name">{item.goodsName}</h2>
                  {item.subTitle && <p className="goods-subtitle">{item.subTitle}</p>}
                  <div className="goods-price-row">
                    {(marketPrices[item.spuId] ?? item.groupPrice) != null && (
                      <Price price={marketPrices[item.spuId] ?? item.groupPrice} size="large" thousands />
                    )}
                    {item.originalPrice != null && item.originalPrice > 0 && (
                      <Price className="goods-original" price={item.originalPrice} size="small" line />
                    )}
                    {item.salesCount != null && item.salesCount > 0 && (
                      <span className="goods-sales">已售{item.salesCount}</span>
                    )}
                  </div>
                </article>
              )
            })}
          </section>
        )}
        {!loading && hasMore && goodsList.length > 0 && (
          <div className="load-more" onClick={loadMore}>加载更多</div>
        )}
      </PullToRefresh>
    </div>
  )
}

export default HomePage
