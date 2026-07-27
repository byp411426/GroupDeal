package cn.byp.domain.goods.service;

import cn.byp.domain.goods.model.entity.CategoryEntity;
import cn.byp.domain.goods.model.entity.GoodsDetailEntity;
import cn.byp.domain.goods.model.entity.SpuEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品服务接口
 *
 * @author linnuo
 */
public interface IGoodsService {

    /**
     * 分页查询上架商品列表
     *
     * @param page 页码（从1开始）
     * @param size 每页条数
     * @return 商品列表
     */
    List<SpuEntity> listGoods(int page, int size);

    /**
     * 按分类分页查询上架商品
     *
     * @param categoryId 分类ID
     * @param page 页码（从1开始）
     * @param size 每页条数
     * @return 商品列表
     */
    List<SpuEntity> listGoodsByCategory(Long categoryId, int page, int size);

    /**
     * 查询商品详情
     *
     * @param spuId 商品ID
     * @return 商品详情
     */
    GoodsDetailEntity getGoodsDetail(Long spuId);

    /**
     * 获取分类树
     *
     * @return 分类树（一级分类含子分类）
     */
    List<CategoryEntity> getCategoryTree();

    /**
     * 统计上架商品总数
     */
    int countOnSale();

    /**
     * 统计分类下上架商品数
     */
    int countByCategoryId(Long categoryId);

    /**
     * 商家上传商品（P2-2）
     * @param params 商品参数 Map
     * @param userId 商家userId
     * @return 新生成的 spuId
     */
    Long createGoods(Map<String, Object> params, String userId);

    /**
     * 商家商品列表：MERCHANT只看自己绑定商家的商品（含下架），未绑定商家返回空列表；
     * merchantUserId 传 null 表示平台视角查全部商家商品
     */
    List<SpuEntity> listMerchantGoods(String merchantUserId, int page, int size);

    /**
     * 更新SKU价格和库存（P2-2）
     */
    void updateSkuPrice(Long skuId, BigDecimal groupPrice, Integer stock);

    /**
     * 更新商品上下架状态（P2-2）
     */
    void updateGoodsStatus(Long spuId, String status);

    /**
     * 关键词搜索上架商品（ES）
     */
    List<SpuEntity> searchGoods(String keyword, int page, int size);

    /**
     * 全量重建上架商品搜索索引
     */
    int reindexOnSaleGoods();
}
