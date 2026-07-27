package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Shop;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 店铺 Dao（shop 表）
 *
 * @author linnuo
 */
@Mapper
public interface IShopDao {

    /**
     * 按店铺ID查询
     */
    Shop queryByShopId(@Param("shopId") Long shopId);

    /**
     * 按商家ID查询全部店铺
     */
    List<Shop> queryByMerchantId(@Param("merchantId") Long merchantId);
}
