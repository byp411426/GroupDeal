package cn.byp.domain.trade.adapter.repository;

import cn.byp.domain.trade.model.aggregate.GroupBuyOrderAggregate;
import cn.byp.domain.trade.model.aggregate.GroupBuyTeamSettlementAggregate;
import cn.byp.domain.trade.model.entity.GroupBuyActivityEntity;
import cn.byp.domain.trade.model.entity.GroupBuyTeamEntity;
import cn.byp.domain.trade.model.entity.MarketPayOrderEntity;
import cn.byp.domain.trade.model.entity.NotifyTaskEntity;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;

import java.util.List;

public interface ITradeRepository {

    MarketPayOrderEntity queryMarketPayOrderEntityByOutTradeNo(String userId, String outTradeNo);

    MarketPayOrderEntity lockMarketPayOrder(GroupBuyOrderAggregate groupBuyOrderAggregate);

    GroupBuyProgressVO queryGroupBuyProgress(String teamId);

    GroupBuyActivityEntity queryGroupBuyActivityEntityByActivityId(Long activityId);

    Integer queryOrderCountByActivityId(Long activityId, String userId);


    GroupBuyTeamEntity queryGroupBuyTeamByTeamId(String teamId);

    boolean settlementMarketPayOrder(GroupBuyTeamSettlementAggregate groupBuyTeamSettlementAggregate);

    boolean isSCBlackIntercept(String source, String channel);

    List<NotifyTaskEntity> queryUnExecutedNotifyTaskList();

    int updateNotifyTaskStatusSuccess(String teamId);

    int updateNotifyTaskStatusError(String teamId);

    int updateNotifyTaskStatusRetry(String teamId);

    List<NotifyTaskEntity> queryUnExecutedNotifyTaskList(String teamId);
}
