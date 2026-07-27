package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Merchant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商家主体 Dao（merchant 表）
 *
 * @author linnuo
 */
@Mapper
public interface IMerchantDao {

    /**
     * 按商家ID查询
     */
    Merchant queryByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 查询全部启用商家
     */
    List<Merchant> queryAll();
}
