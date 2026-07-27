package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Sku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * sku 商品信息 Dao
 * @author linnuo
 */
@Mapper
public interface ISkuDao {

    /**
     * 查询SKU列表
     */
    List<Sku> querySkuList();

    /**
     * 根据 goodsId 查询SKU（goods_id 唯一）
     */
    Sku querySkuByGoodsId(@Param("goodsId") String goodsId);
}
