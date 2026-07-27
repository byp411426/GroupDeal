package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 商品SPU Dao（goods_spu 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsSpuDao {

    /**
     * 按SPU ID查询
     */
    GoodsSpu queryBySpuId(@Param("spuId") Long spuId);

    /**
     * 分页查询上架商品
     */
    List<GoodsSpu> queryOnSaleList(@Param("offset") int offset, @Param("limit") int limit);

    /**
     * 按分类分页查询上架商品
     */
    List<GoodsSpu> queryByCategoryId(@Param("categoryId") Long categoryId,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    /**
     * 按商家查询商品（含全部状态，带SKU价格/销量聚合；merchantId为null时查全部商家）
     */
    List<GoodsSpu> queryByMerchantId(@Param("merchantId") Long merchantId,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    /**
     * 统计上架商品总数
     */
    int countOnSale();

    /**
     * 统计分类下上架商品数
     */
    int countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 更新商品状态
     */
    int updateStatus(@Param("spuId") Long spuId, @Param("status") String status);

    /**
     * 更新运营权重
     */
    int updateRecommendWeight(@Param("spuId") Long spuId, @Param("recommendWeight") Integer recommendWeight);

    // P2-2: 商家端写操作
    void insertGoodsSpu(Map<String, Object> spuData);
    void insertLegacySku(@Param("goodsId") String goodsId, @Param("goodsName") String goodsName);
    void insertScSkuActivity(@Param("goodsId") String goodsId, @Param("activityId") Long activityId);
}
