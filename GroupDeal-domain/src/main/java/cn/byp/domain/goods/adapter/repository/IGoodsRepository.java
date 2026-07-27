package cn.byp.domain.goods.adapter.repository;

import cn.byp.domain.goods.model.entity.CategoryEntity;
import cn.byp.domain.goods.model.entity.GoodsDetailEntity;
import cn.byp.domain.goods.model.entity.SkuEntity;
import cn.byp.domain.goods.model.entity.SpuEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品仓储接口（端口，由 infrastructure 层实现）
 *
 * @author linnuo
 */
public interface IGoodsRepository {

    /**
     * 分页查询上架商品列表
     */
    List<SpuEntity> queryOnSaleList(int page, int size);

    /**
     * 按分类分页查询上架商品
     */
    List<SpuEntity> queryOnSaleListByCategory(Long categoryId, int page, int size);

    /**
     * 查询商家账号绑定的商家ID（merchant_user 表），未绑定返回 null
     */
    Long queryMerchantIdByUserId(String userId);

    /**
     * 查询商家账号绑定的店铺ID（merchant_user 表），未绑定返回 null
     */
    Long queryShopIdByUserId(String userId);

    /**
     * 通过拼团链路使用的 legacy SKU 编码查询所属 SPU，未找到返回 null。
     */
    SpuEntity querySpuBySkuCode(String skuCode);

    /**
     * 按商家分页查询商品（含全部上下架状态；merchantId为null时查全部商家）
     */
    List<SpuEntity> queryGoodsByMerchantId(Long merchantId, int page, int size);

    /**
     * 查询商品详情（SPU + SKU + 图片 + 店铺）
     */
    GoodsDetailEntity queryGoodsDetail(Long spuId);

    /**
     * 查询SPU的SKU列表
     */
    List<SkuEntity> querySkuListBySpuId(Long spuId);

    /**
     * 查询SPU的默认SKU
     */
    SkuEntity queryDefaultSkuBySpuId(Long spuId);

    /**
     * 统计上架商品总数
     */
    int countOnSale();

    /**
     * 统计分类下上架商品数
     */
    int countByCategoryId(Long categoryId);

    /**
     * 查询全部分类树
     */
    List<CategoryEntity> queryAllCategories();

    // ==================== P2-2: 商家端写操作 ====================

    void insertGoodsSpu(Map<String, Object> spuData);
    void insertGoodsSku(Map<String, Object> skuData);
    void insertGoodsImage(Long spuId, String imageUrl, int sortOrder);
    void insertLegacySku(String goodsId, String goodsName);
    void insertScSkuActivity(String goodsId, Long activityId);
    void updateSkuPrice(Long skuId, BigDecimal groupPrice, Integer stock);
    void updateGoodsStatus(Long spuId, String status);
}
