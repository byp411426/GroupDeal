package cn.byp.domain.activity.adapter.repository;

import cn.byp.domain.activity.model.entity.UserGroupBuyOrderDetailEntity;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.model.valobj.ScSkuActivityVO;
import cn.byp.domain.activity.model.valobj.SkuVO;
import cn.byp.domain.activity.model.valobj.TeamStatisticVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 活动仓储
 * @create 2024-12-21 10:06
 */
public interface IActivityRepository {

    GroupBuyActivityDiscountVO queryGroupBuyActivityDiscountVO(Long activityId);

    SkuVO querySkuByGoodsId(String goodsId);

    ScSkuActivityVO querySCSkuActivityBySCGoodsId(String source, String channel, String goodsId);


    boolean isTagCrowdRange(String tagId, String userId);

    boolean downgradeSwitch();

    boolean cutRange(String userId);


    List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailListByOwner(Long activityId, String userId, Integer ownerCount);

    List<UserGroupBuyOrderDetailEntity> queryInProgressUserGroupBuyOrderDetailListByRandom(Long activityId, String userId, String goodsId, Integer randomCount);

    TeamStatisticVO queryTeamStatisticByActivityId(Long activityId);
}
