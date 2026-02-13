package cn.byp.domain.trade.adapter.repository;

import cn.byp.domain.trade.model.aggregate.GroupBuyOrderAggregate;
import cn.byp.domain.trade.model.aggregate.GroupBuyTeamSettlementAggregate;
import cn.byp.domain.trade.model.entity.GroupBuyActivityEntity;
import cn.byp.domain.trade.model.entity.GroupBuyTeamEntity;
import cn.byp.domain.trade.model.entity.MarketPayOrderEntity;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;

public interface ITradeRepository {

    MarketPayOrderEntity queryMarketPayOrderEntityByOutTradeNo(String userId, String outTradeNo);

    MarketPayOrderEntity lockMarketPayOrder(GroupBuyOrderAggregate groupBuyOrderAggregate);

    GroupBuyProgressVO queryGroupBuyProgress(String teamId);

    GroupBuyActivityEntity queryGroupBuyActivityEntityByActivityId(Long activityId);

    Integer queryOrderCountByActivityId(Long activityId, String userId);


    GroupBuyTeamEntity queryGroupBuyTeamByTeamId(String teamId);

    void settlementMarketPayOrder(GroupBuyTeamSettlementAggregate groupBuyTeamSettlementAggregate);

    boolean isSCBlackIntercept(String source, String channel);

}
