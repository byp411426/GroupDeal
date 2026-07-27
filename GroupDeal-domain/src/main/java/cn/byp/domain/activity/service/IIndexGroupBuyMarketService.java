package cn.byp.domain.activity.service;

import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.activity.model.entity.UserGroupBuyOrderDetailEntity;
import cn.byp.domain.activity.model.valobj.TeamStatisticVO;

import java.util.List;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 首页营销服务接口
 * @create 2024-12-14 13:39
 */
public interface IIndexGroupBuyMarketService {

    TrialBalanceEntity indexMarketTrial(MarketProductEntity marketProductEntity) throws Exception;

    TeamStatisticVO queryTeamStatisticByActivityId(Long activityId);

    List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailList(Long activityId, String userId, String goodsId, Integer ownerCount, Integer randomCount);
}
