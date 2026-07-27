package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品SKU Dao（goods_sku 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsSkuDao {

    /**
     * 按SKU ID查询
     */
    GoodsSku queryBySkuId(@Param("skuId") Long skuId);

    /**
     * 按SPU ID查询全部SKU
     */
    List<GoodsSku> queryBySpuId(@Param("spuId") Long spuId);

    /**
     * 查询SPU的默认SKU（拼团桥接SKU）
     */
    GoodsSku queryDefaultSkuBySpuId(@Param("spuId") Long spuId);

    /**
     * 按SKU编码查询（legacy桥接）
     */
    GoodsSku queryBySkuCode(@Param("skuCode") String skuCode);

    // P2-2: 商家端写操作
    void insertGoodsSku(Map<String, Object> skuData);
    void updateSkuPrice(@Param("skuId") Long skuId, @Param("groupPrice") BigDecimal groupPrice, @Param("stock") Integer stock);
}
