package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GroupBuyActivity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author linnuo
 */
@Mapper
public interface IGroupBuyActivityDao {


    List<GroupBuyActivity> queryGroupBuyActivityList();
    //根据活动ID去查，就相当于变成原先是sc和channel去查活动ID，现在变成了，在对应表中用商品查对应的活动ID，然后用活动ID去查活动信息
    GroupBuyActivity queryValidGroupBuyActivityById(GroupBuyActivity groupBuyActivityReq);

    GroupBuyActivity queryGroupBuyActivityByActivityId(Long activityId);
}
