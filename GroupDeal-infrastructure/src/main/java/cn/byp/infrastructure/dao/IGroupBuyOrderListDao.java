package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GroupBuyOrderList;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Date;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 用户拼单明细
 * @create 2025-01-11 09:07
 */
@Mapper
public interface IGroupBuyOrderListDao {

    void insert(GroupBuyOrderList groupBuyOrderListReq);

    //查询拼团订单详情
    GroupBuyOrderList queryGroupBuyOrderRecordByOutTradeNo(GroupBuyOrderList groupBuyOrderListReq);

    GroupBuyOrderList queryRefundOrderByOutTradeNo(GroupBuyOrderList groupBuyOrderListReq);

    Integer queryOrderCountByActivityId(GroupBuyOrderList groupBuyOrderListReq);

    Integer queryUserJoinTeamCount(GroupBuyOrderList groupBuyOrderListReq);

    int updateOrderStatus2COMPLETE(GroupBuyOrderList groupBuyOrderListReq);

    int updateDeliveryCompleted(GroupBuyOrderList groupBuyOrderListReq);

    int updateOrderStatus2REFUND(GroupBuyOrderList groupBuyOrderListReq);

    int updateOrderStatusPaid2REFUND(GroupBuyOrderList groupBuyOrderListReq);

    List<String> queryGroupBuyCompleteOrderOutTradeNoListByTeamId(String teamId);

    List<GroupBuyOrderList> queryInProgressUserGroupBuyOrderDetailListByActivityId(Long activityId);

    List<GroupBuyOrderList> queryInProgressUserGroupBuyOrderDetailListByRandom(GroupBuyOrderList groupBuyOrderListReq);

    List<GroupBuyOrderList> queryInProgressUserGroupBuyOrderDetailListByUserId(GroupBuyOrderList groupBuyOrderListReq);

    List<GroupBuyOrderList> queryTimeoutUnpaidOrderList(Integer limit);

    List<GroupBuyOrderList> queryUserGroupBuyOrderList(String userId);

    /**
     * 查询团内所有成员的订单明细
     */
    List<GroupBuyOrderList> queryOrderListByTeamId(@Param("teamId") String teamId);

    /**
     * 刷新所有 mock 订单明细的过期时间（关联 is_mock=1 AND status=0 的团）
     */
    int refreshMockOrderListEndTime(@Param("endTime") Date endTime);
}
