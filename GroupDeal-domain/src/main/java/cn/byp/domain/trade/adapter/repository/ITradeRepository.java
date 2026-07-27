package cn.byp.domain.trade.adapter.repository;

import cn.byp.domain.trade.model.aggregate.GroupBuyOrderAggregate;
import cn.byp.domain.trade.model.aggregate.GroupBuyTeamSettlementAggregate;
import cn.byp.domain.trade.model.entity.*;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;

import java.util.List;

public interface ITradeRepository {

    MarketPayOrderEntity queryMarketPayOrderEntityByOutTradeNo(String userId, String outTradeNo);

    MarketPayOrderEntity lockMarketPayOrder(GroupBuyOrderAggregate groupBuyOrderAggregate);

    GroupBuyProgressVO queryGroupBuyProgress(String teamId);

    GroupBuyActivityEntity queryGroupBuyActivityEntityByActivityId(Long activityId);

    Integer queryOrderCountByActivityId(Long activityId, String userId);

    Integer queryUserJoinTeamCount(String teamId, String userId);

    GroupBuyTeamEntity queryGroupBuyTeamByTeamId(String teamId);

    boolean settlementMarketPayOrder(GroupBuyTeamSettlementAggregate groupBuyTeamSettlementAggregate);

    boolean isSCBlackIntercept(String source, String channel);

    List<NotifyTaskEntity> queryUnExecutedNotifyTaskList();

    int updateNotifyTaskStatusSuccess(String teamId);

    int updateNotifyTaskStatusError(String teamId);

    int updateNotifyTaskStatusRetry(String teamId);

    List<NotifyTaskEntity> queryUnExecutedNotifyTaskList(String teamId);

    List<DeliveryTaskEntity> queryUnExecutedDeliveryTaskList();

    boolean markDeliveryCompleted(String userId, String outTradeNo, String deliveryMsg);

    int updateDeliveryTaskStatusSuccess(String outTradeNo, String deliveryMsg);

    /**
     * 取消订单
     */
    boolean cancelOrder(String userId, String outTradeNo);

    /**
     * 查询用户订单列表
     */
    List<UserOrderEntity> queryUserOrderList(String userId);

    /**
     * 扫描并关闭超时未支付订单
     */
    int cancelTimeoutOrders(Integer limit);

    /**
     * 查询已到期但仍在拼单中的团
     */
    List<GroupBuyTeamEntity> queryExpiredTeams(Integer limit);

    /**
     * 将团状态更新为失败（status=2）
     */
    boolean markTeamAsFailed(String teamId);

    /**
     * 查询团内所有成员的订单信息
     */
    List<TeamMemberOrderEntity> queryTeamMemberOrders(String teamId);

    /**
     * 刷新所有进行中 mock 团的过期时间
     * @param validEndTime 新的过期时间
     * @return 更新的团数量
     */
    int refreshMockInProgressTeamValidity(java.util.Date validEndTime);

    /**
     * 刷新所有 mock 订单明细的过期时间
     * @param endTime 新的过期时间
     * @return 更新的明细数量
     */
    int refreshMockOrderListEndTime(java.util.Date endTime);

    /**
     * 统计进行中 mock 团数量
     */
    int countMockInProgressTeams();
}
