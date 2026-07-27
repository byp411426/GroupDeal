package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GroupBuyActivity;
import cn.byp.infrastructure.dao.po.GroupBuyDiscount;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author linnuo
 */

@Mapper
public interface IGroupBuyDiscountDao {
    List<GroupBuyDiscount> queryGroupBuyDiscountList();
    GroupBuyDiscount queryGroupBuyActivityDiscountByDiscountId(String discountId);
}
