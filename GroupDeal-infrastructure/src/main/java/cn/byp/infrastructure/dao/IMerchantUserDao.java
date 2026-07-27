package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.MerchantUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商家用户关联 Dao（merchant_user 表）
 *
 * @author linnuo
 */
@Mapper
public interface IMerchantUserDao {

    List<MerchantUser> queryByUserId(@Param("userId") String userId);

    List<MerchantUser> queryByMerchantId(@Param("merchantId") Long merchantId);
}
