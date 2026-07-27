package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.aggregate.GroupBuyOrderAggregate;
import cn.byp.domain.trade.model.aggregate.GroupBuyTeamSettlementAggregate;
import cn.byp.domain.trade.model.entity.*;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;
import cn.byp.domain.trade.model.valobj.TradeOrderStatusEnumVO;
import cn.byp.infrastructure.dao.IGroupBuyActivityDao;
import cn.byp.infrastructure.dao.IDeliveryTaskDao;
import cn.byp.infrastructure.dao.IGroupBuyOrderDao;
import cn.byp.infrastructure.dao.IGroupBuyOrderListDao;
import cn.byp.infrastructure.dao.IMarketingDao;
import cn.byp.infrastructure.dao.INotifyTaskDao;
import cn.byp.infrastructure.dao.po.DeliveryTask;
import cn.byp.infrastructure.dao.po.GroupBuyActivity;
import cn.byp.infrastructure.dao.po.GroupBuyOrder;
import cn.byp.infrastructure.dao.po.GroupBuyOrderList;
import cn.byp.infrastructure.dao.po.NotifyTask;
import cn.byp.infrastructure.dao.po.UserCoupon;
import cn.byp.infrastructure.dcc.DCCService;
import cn.byp.types.common.Constants;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.enums.ActivityStatusEnumVO;
import cn.byp.types.enums.GroupBuyOrderEnumVO;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Repository
public class TradeRepository implements ITradeRepository {
    @Resource
    private IGroupBuyOrderDao groupBuyOrderDao;
    @Resource
    private IGroupBuyOrderListDao groupBuyOrderListDao;
    @Resource
    private IGroupBuyActivityDao groupBuyActivityDao;
    @Resource
    private IDeliveryTaskDao deliveryTaskDao;
    @Resource
    private INotifyTaskDao notifyTaskDao;
    @Resource
    private IMarketingDao marketingDao;
    @Resource
    private DCCService dccService;



    @Override
    public MarketPayOrderEntity queryMarketPayOrderEntityByOutTradeNo(String userId, String outTradeNo) {
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setUserId(userId);
        groupBuyOrderListReq.setOutTradeNo(outTradeNo);
        //查询拼团订单详情，请求参数就是GroupBuyOrderList对象，需要对用户ID和外部单号封装一下
        GroupBuyOrderList groupBuyOrderListRes = groupBuyOrderListDao.queryGroupBuyOrderRecordByOutTradeNo(groupBuyOrderListReq);
        if(null == groupBuyOrderListRes){
            return null;
        }
        //封装我们自己的对象
        return MarketPayOrderEntity.builder()
                .teamId(groupBuyOrderListRes.getTeamId())
                .orderId(groupBuyOrderListRes.getOrderId())
                .originalPrice(groupBuyOrderListRes.getOriginalPrice())
                .deductionPrice(groupBuyOrderListRes.getDeductionPrice())
                .couponDiscountPrice(groupBuyOrderListRes.getCouponDiscountPrice())
                .payPrice(groupBuyOrderListRes.getPayPrice())
                .couponId(groupBuyOrderListRes.getCouponId())
                .couponName(groupBuyOrderListRes.getCouponName())
                .couponType(groupBuyOrderListRes.getCouponType())
                .createTime(groupBuyOrderListRes.getCreateTime())
                .tradeOrderStatusEnumVO(TradeOrderStatusEnumVO.valueOf(groupBuyOrderListRes.getStatus()))
                .build();
    }

    @Transactional(timeout = 500)
    @Override
    public MarketPayOrderEntity lockMarketPayOrder(GroupBuyOrderAggregate groupBuyOrderAggregate) {

        /** 用户实体对象 */
        UserEntity userEntity = groupBuyOrderAggregate.getUserEntity();
        /** 支付活动实体对象 */
        PayActivityEntity payActivityEntity = groupBuyOrderAggregate.getPayActivityEntity();
        /** 支付优惠实体对象 */
        PayDiscountEntity payDiscountEntity  = groupBuyOrderAggregate.getPayDiscountEntity();
        //拼团活动限制的次数,可能为空，为空就不限制
        Integer userTakeOrderCount = groupBuyOrderAggregate.getUserTakeOrderCount();

        //teamID有可能为空，也有可能不为空，为空是首次发起拼团，不为空是和别人组队
        String teamId = payActivityEntity.getTeamId();
        if(StringUtils.isBlank(teamId)){
            // 使用雪花算法生成唯一的拼团ID
            teamId = SnowflakeIdGenerator.getInstance().nextIdStr();
            //构建拼团对象

            // 计算拼团有效时间
            Date validStartTime = new Date();
            Date validEndTime = new Date(validStartTime.getTime() + payActivityEntity.getValidTime() * 60 * 1000L);

            GroupBuyOrder groupBuyOrder = GroupBuyOrder.builder()
                    .teamId(teamId)
                    .activityId(payActivityEntity.getActivityId())
                    .source(payDiscountEntity.getSource())
                    .channel(payDiscountEntity.getChannel())
                    .originalPrice(payDiscountEntity.getOriginalPrice())
                    .deductionPrice(payDiscountEntity.getDeductionPrice())
                    .payPrice(payDiscountEntity.getOriginalPrice().subtract(payDiscountEntity.getDeductionPrice()))
                    .targetCount(payActivityEntity.getTargetCount())
                    .completeCount(0)
                    .lockCount(1)
                    .validStartTime(validStartTime)
                    .validEndTime(validEndTime)
                    .notifyUrl(payDiscountEntity.getNotifyUrl())
                    .build();
            groupBuyOrderDao.insert(groupBuyOrder);
        }else{
            // 更新记录 - 如果更新记录不等于1，则表示拼团已满，抛出异常
            int updateAddTargetCount = groupBuyOrderDao.updateAddLockCount(teamId);
            if (1 != updateAddTargetCount) {
                throw new AppException(ResponseCode.E0005);
            }
        }
        //产生拼团明细
        //产生一笔单号（使用雪花算法生成唯一订单ID）
        String orderId = SnowflakeIdGenerator.getInstance().nextIdStr();
        //把明细写到数据库中
        GroupBuyOrderList groupBuyOrderListReq = GroupBuyOrderList.builder()
                .userId(userEntity.getUserId())
                .teamId(teamId)
                .orderId(orderId)
                .activityId(payActivityEntity.getActivityId())
                .startTime(payActivityEntity.getStartTime())
                .endTime(payActivityEntity.getEndTime())
                .goodsId(payDiscountEntity.getGoodsId())
                .source(payDiscountEntity.getSource())
                .channel(payDiscountEntity.getChannel())
                .originalPrice(payDiscountEntity.getOriginalPrice())
                .deductionPrice(payDiscountEntity.getDeductionPrice())
                .payPrice(payDiscountEntity.getPayPrice())
                .couponDiscountPrice(payDiscountEntity.getCouponDiscountPrice())
                .couponId(payDiscountEntity.getCouponId())
                .couponName(payDiscountEntity.getCouponName())
                .couponType(payDiscountEntity.getCouponType())
                .status(TradeOrderStatusEnumVO.CREATE.getCode())
                .outTradeNo(payDiscountEntity.getOutTradeNo())
                // 构建 bizId 唯一值；活动id_用户id_参与次数累加
                .bizId(payActivityEntity.getActivityId() + Constants.UNDERLINE + userEntity.getUserId() + Constants.UNDERLINE + (userTakeOrderCount + 1))

                .build();
        //防止唯一索引冲突
        try {
            // 写入拼团记录
            groupBuyOrderListDao.insert(groupBuyOrderListReq);
        } catch (DuplicateKeyException e) {
            throw new AppException(ResponseCode.INDEX_EXCEPTION);
        }

        if (StringUtils.isNotBlank(payDiscountEntity.getCouponId())) {
            int lockCouponCount = marketingDao.lockUserCoupon(userEntity.getUserId(), payDiscountEntity.getCouponId(), payDiscountEntity.getOutTradeNo());
            if (1 != lockCouponCount) {
                throw new AppException(ResponseCode.E0208);
            }
        }

        return MarketPayOrderEntity.builder()
                .teamId(teamId)
                .orderId(orderId)
                .originalPrice(payDiscountEntity.getOriginalPrice())
                .deductionPrice(payDiscountEntity.getDeductionPrice())
                .couponDiscountPrice(payDiscountEntity.getCouponDiscountPrice())
                .payPrice(payDiscountEntity.getPayPrice())
                .couponId(payDiscountEntity.getCouponId())
                .couponName(payDiscountEntity.getCouponName())
                .couponType(payDiscountEntity.getCouponType())
                .tradeOrderStatusEnumVO(TradeOrderStatusEnumVO.CREATE)
                .build();
    }

    @Override
    public GroupBuyProgressVO queryGroupBuyProgress(String teamId) {
        GroupBuyOrder groupBuyOrder = groupBuyOrderDao.queryGroupBuyProgress(teamId);
        if (null == groupBuyOrder) {
            return null;
        }


        return GroupBuyProgressVO.builder()
                .targetCount(groupBuyOrder.getTargetCount())
                .completeCount(groupBuyOrder.getCompleteCount())
                .lockCount(groupBuyOrder.getLockCount())
                .originalPrice(groupBuyOrder.getOriginalPrice())
                .deductionPrice(groupBuyOrder.getDeductionPrice())
                .payPrice(groupBuyOrder.getPayPrice())
                .build();
    }

    @Override
    public GroupBuyActivityEntity queryGroupBuyActivityEntityByActivityId(Long activityId) {
        GroupBuyActivity groupBuyActivity = groupBuyActivityDao.queryGroupBuyActivityByActivityId(activityId);
        return GroupBuyActivityEntity.builder()
                .activityId(groupBuyActivity.getActivityId())
                .activityName(groupBuyActivity.getActivityName())
                .discountId(groupBuyActivity.getDiscountId())
                .groupType(groupBuyActivity.getGroupType())
                .takeLimitCount(groupBuyActivity.getTakeLimitCount())
                .target(groupBuyActivity.getTarget())
                .validTime(groupBuyActivity.getValidTime())
                .status(ActivityStatusEnumVO.valueOf(groupBuyActivity.getStatus()))
                .startTime(groupBuyActivity.getStartTime())
                .endTime(groupBuyActivity.getEndTime())
                .tagId(groupBuyActivity.getTagId())
                .tagScope(groupBuyActivity.getTagScope())
                .build();
    }

    @Override
    public Integer queryOrderCountByActivityId(Long activityId, String userId) {
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setActivityId(activityId);
        groupBuyOrderListReq.setUserId(userId);
        return groupBuyOrderListDao.queryOrderCountByActivityId(groupBuyOrderListReq);
    }

    @Override
    public Integer queryUserJoinTeamCount(String teamId, String userId) {
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setTeamId(teamId);
        groupBuyOrderListReq.setUserId(userId);
        return groupBuyOrderListDao.queryUserJoinTeamCount(groupBuyOrderListReq);
    }


    @Override
    public GroupBuyTeamEntity queryGroupBuyTeamByTeamId(String teamId) {
        GroupBuyOrder groupBuyOrder = groupBuyOrderDao.queryGroupBuyTeamByTeamId(teamId);
        if (null == groupBuyOrder) {
            return null;
        }
        return GroupBuyTeamEntity.builder()
                .teamId(groupBuyOrder.getTeamId())
                .activityId(groupBuyOrder.getActivityId())
                .targetCount(groupBuyOrder.getTargetCount())
                .completeCount(groupBuyOrder.getCompleteCount())
                .lockCount(groupBuyOrder.getLockCount())
                .status(GroupBuyOrderEnumVO.valueOf(groupBuyOrder.getStatus()))
                .validStartTime(groupBuyOrder.getValidStartTime())
                .validEndTime(groupBuyOrder.getValidEndTime())
                .notifyUrl(groupBuyOrder.getNotifyUrl())
                .build();
    }



    @Transactional(timeout = 500)
    @Override
    public boolean settlementMarketPayOrder(GroupBuyTeamSettlementAggregate groupBuyTeamSettlementAggregate) {

        UserEntity userEntity = groupBuyTeamSettlementAggregate.getUserEntity();
        GroupBuyTeamEntity groupBuyTeamEntity = groupBuyTeamSettlementAggregate.getGroupBuyTeamEntity();
        TradePaySuccessEntity tradePaySuccessEntity = groupBuyTeamSettlementAggregate.getTradePaySuccessEntity();

        // 1. 更新拼团订单明细状态
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setUserId(userEntity.getUserId());
        groupBuyOrderListReq.setOutTradeNo(tradePaySuccessEntity.getOutTradeNo());
        groupBuyOrderListReq.setOutTradeTime(tradePaySuccessEntity.getOutTradeTime());
        GroupBuyOrderList currentOrderRecord = groupBuyOrderListDao.queryGroupBuyOrderRecordByOutTradeNo(groupBuyOrderListReq);
        if (null == currentOrderRecord) {
            throw new AppException(ResponseCode.E0104);
        }

        int updateOrderListStatusCount = groupBuyOrderListDao.updateOrderStatus2COMPLETE(groupBuyOrderListReq);
        if (1 != updateOrderListStatusCount) {
            throw new AppException(ResponseCode.UPDATE_ZERO);
        }

        useCouponIfNecessary(userEntity.getUserId(), currentOrderRecord);

        DeliveryTask deliveryTask = DeliveryTask.builder()
                .userId(userEntity.getUserId())
                .teamId(groupBuyTeamEntity.getTeamId())
                .outTradeNo(tradePaySuccessEntity.getOutTradeNo())
                .deliveryCount(0)
                .deliveryStatus(0)
                .deliveryMsg("待模拟发货")
                .build();
        deliveryTaskDao.insert(deliveryTask);

        // 2. 更新拼团达成数量（锁单数量不减少，因为它代表参与拼团的总人数）
        int updateAddCount = groupBuyOrderDao.updateAddCompleteCount(groupBuyTeamEntity.getTeamId());
        if (1 != updateAddCount) {
            throw new AppException(ResponseCode.UPDATE_ZERO);
        }

        // 3. 更新拼团完成状态
        if (groupBuyTeamEntity.getTargetCount() - groupBuyTeamEntity.getCompleteCount() == 1) {
            int updateOrderStatusCount = groupBuyOrderDao.updateOrderStatus2COMPLETE(groupBuyTeamEntity.getTeamId());
            if (1 != updateOrderStatusCount) {
                throw new AppException(ResponseCode.UPDATE_ZERO);
            }

            // 查询拼团交易完成外部单号列表
            List<String> outTradeNoList = groupBuyOrderListDao.queryGroupBuyCompleteOrderOutTradeNoListByTeamId(groupBuyTeamEntity.getTeamId());

            // 拼团完成写入回调任务记录
            NotifyTask notifyTask = new NotifyTask();
            notifyTask.setActivityId(groupBuyTeamEntity.getActivityId());
            notifyTask.setTeamId(groupBuyTeamEntity.getTeamId());
            // 兼容旧数据：如果 notifyUrl 为空，使用默认值
            notifyTask.setNotifyUrl(StringUtils.isNotBlank(groupBuyTeamEntity.getNotifyUrl())
                    ? groupBuyTeamEntity.getNotifyUrl()
                    : "暂无");
            notifyTask.setNotifyCount(0);
            notifyTask.setNotifyStatus(0);
            notifyTask.setParameterJson(JSON.toJSONString(new HashMap<String, Object>() {{
                put("teamId", groupBuyTeamEntity.getTeamId());
                put("outTradeNoList", outTradeNoList);
            }}));

            notifyTaskDao.insert(notifyTask);
            return true;
        }
        return false;

    }

    @Override
    public boolean isSCBlackIntercept(String source, String channel) {
        return dccService.isSCBlackIntercept(source, channel);
    }


    @Override
    public List<NotifyTaskEntity> queryUnExecutedNotifyTaskList() {
        List<NotifyTask> notifyTaskList = notifyTaskDao.queryUnExecutedNotifyTaskList();
        if (notifyTaskList.isEmpty()) return new ArrayList<>();

        List<NotifyTaskEntity> notifyTaskEntities = new ArrayList<>();
        for (NotifyTask notifyTask : notifyTaskList) {

            NotifyTaskEntity notifyTaskEntity = NotifyTaskEntity.builder()
                        .teamId(notifyTask.getTeamId())
                        .notifyUrl(notifyTask.getNotifyUrl())
                        .notifyCount(notifyTask.getNotifyCount())
                        .parameterJson(notifyTask.getParameterJson())
                        .build();

            notifyTaskEntities.add(notifyTaskEntity);
        }

        return notifyTaskEntities;
    }

    @Override
    public List<NotifyTaskEntity> queryUnExecutedNotifyTaskList(String teamId) {
        NotifyTask notifyTask = notifyTaskDao.queryUnExecutedNotifyTaskByTeamId(teamId);
        if (null == notifyTask) return new ArrayList<>();
        return Collections.singletonList(NotifyTaskEntity.builder()
                .teamId(notifyTask.getTeamId())
                .notifyUrl(notifyTask.getNotifyUrl())
                .notifyCount(notifyTask.getNotifyCount())
                .parameterJson(notifyTask.getParameterJson())
                .build());
    }

    @Override
    public int updateNotifyTaskStatusSuccess(String teamId) {
        return notifyTaskDao.updateNotifyTaskStatusSuccess(teamId);
    }

    @Override
    public int updateNotifyTaskStatusError(String teamId) {
        return notifyTaskDao.updateNotifyTaskStatusError(teamId);
    }

    @Override
    public int updateNotifyTaskStatusRetry(String teamId) {
        return notifyTaskDao.updateNotifyTaskStatusRetry(teamId);
    }

    @Override
    public List<DeliveryTaskEntity> queryUnExecutedDeliveryTaskList() {
        List<DeliveryTask> deliveryTasks = deliveryTaskDao.queryUnExecutedDeliveryTaskList();
        if (deliveryTasks.isEmpty()) {
            return new ArrayList<>();
        }

        List<DeliveryTaskEntity> result = new ArrayList<>();
        for (DeliveryTask deliveryTask : deliveryTasks) {
            result.add(DeliveryTaskEntity.builder()
                    .userId(deliveryTask.getUserId())
                    .teamId(deliveryTask.getTeamId())
                    .outTradeNo(deliveryTask.getOutTradeNo())
                    .deliveryCount(deliveryTask.getDeliveryCount())
                    .deliveryMsg(deliveryTask.getDeliveryMsg())
                    .build());
        }
        return result;
    }

    @Override
    public boolean markDeliveryCompleted(String userId, String outTradeNo, String deliveryMsg) {
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setUserId(userId);
        groupBuyOrderListReq.setOutTradeNo(outTradeNo);
        groupBuyOrderListReq.setDeliveryMsg(deliveryMsg);
        return 1 == groupBuyOrderListDao.updateDeliveryCompleted(groupBuyOrderListReq);
    }

    @Override
    public int updateDeliveryTaskStatusSuccess(String outTradeNo, String deliveryMsg) {
        DeliveryTask deliveryTask = new DeliveryTask();
        deliveryTask.setOutTradeNo(outTradeNo);
        deliveryTask.setDeliveryMsg(deliveryMsg);
        return deliveryTaskDao.updateDeliveryTaskStatusSuccess(deliveryTask);
    }

    @Transactional(timeout = 500)
    @Override
    public boolean cancelOrder(String userId, String outTradeNo) {
        // 1. 查询订单信息，获取 teamId
        GroupBuyOrderList groupBuyOrderListReq = new GroupBuyOrderList();
        groupBuyOrderListReq.setUserId(userId);
        groupBuyOrderListReq.setOutTradeNo(outTradeNo);
        GroupBuyOrderList orderRecord = groupBuyOrderListDao.queryGroupBuyOrderRecordByOutTradeNo(groupBuyOrderListReq);
        if (orderRecord == null) {
            return false;
        }

        if (TradeOrderStatusEnumVO.CLOSE.getCode().equals(orderRecord.getStatus())) {
            return true;
        }

        // 2. 更新订单状态为退单（status=2）
        int updateCount = groupBuyOrderListDao.updateOrderStatus2REFUND(groupBuyOrderListReq);
        if (updateCount != 1) {
            return false;
        }

        releaseCouponIfNecessary(userId, orderRecord);

        // 3. 减少拼团锁单数量
        groupBuyOrderDao.updateSubtractionLockCount(orderRecord.getTeamId());

        return true;
    }

    @Override
    public List<UserOrderEntity> queryUserOrderList(String userId) {
        List<GroupBuyOrderList> poList = groupBuyOrderListDao.queryUserGroupBuyOrderList(userId);
        // 将 PO 转换为领域实体
        return poList.stream().map(po -> UserOrderEntity.builder()
                .orderId(po.getOrderId())
                .teamId(po.getTeamId())
                .activityId(po.getActivityId())
                .goodsId(po.getGoodsId())
                .goodsName(po.getGoodsName())
                .originalPrice(po.getOriginalPrice())
                .deductionPrice(po.getDeductionPrice())
                .couponDiscountPrice(po.getCouponDiscountPrice())
                .payPrice(po.getPayPrice())
                .couponId(po.getCouponId())
                .couponName(po.getCouponName())
                .couponType(po.getCouponType())
                .status(po.getStatus())
                .deliveryStatus(po.getDeliveryStatus())
                .teamStatus(po.getTeamStatus())
                .targetCount(po.getTargetCount())
                .completeCount(po.getCompleteCount())
                .outTradeNo(po.getOutTradeNo())
                .outTradeTime(po.getOutTradeTime())
                .createTime(po.getCreateTime())
                .build())
                .toList();
    }

    @Override
    @Transactional(timeout = 500)
    public int cancelTimeoutOrders(Integer limit) {
        int queryLimit = (null == limit || limit <= 0) ? 100 : limit;
        List<GroupBuyOrderList> timeoutOrderList = groupBuyOrderListDao.queryTimeoutUnpaidOrderList(queryLimit);
        if (timeoutOrderList.isEmpty()) {
            return 0;
        }

        int cancelCount = 0;
        for (GroupBuyOrderList timeoutOrder : timeoutOrderList) {
            if (StringUtils.isBlank(timeoutOrder.getUserId()) || StringUtils.isBlank(timeoutOrder.getOutTradeNo())) {
                continue;
            }
            if (cancelOrder(timeoutOrder.getUserId(), timeoutOrder.getOutTradeNo())) {
                cancelCount += 1;
            }
        }
        return cancelCount;
    }

    @Override
    public List<GroupBuyTeamEntity> queryExpiredTeams(Integer limit) {
        int queryLimit = (null == limit || limit <= 0) ? 50 : limit;
        List<GroupBuyOrder> expiredOrders = groupBuyOrderDao.queryExpiredTeams(queryLimit);
        if (null == expiredOrders || expiredOrders.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return expiredOrders.stream().map(o -> GroupBuyTeamEntity.builder()
                .teamId(o.getTeamId())
                .activityId(o.getActivityId())
                .targetCount(o.getTargetCount())
                .completeCount(o.getCompleteCount())
                .lockCount(o.getLockCount())
                .status(GroupBuyOrderEnumVO.valueOf(o.getStatus()))
                .validStartTime(o.getValidStartTime())
                .validEndTime(o.getValidEndTime())
                .notifyUrl(o.getNotifyUrl())
                .build()).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public boolean markTeamAsFailed(String teamId) {
        return groupBuyOrderDao.updateOrderStatus2FAIL(teamId) > 0;
    }

    @Override
    public List<TeamMemberOrderEntity> queryTeamMemberOrders(String teamId) {
        List<GroupBuyOrderList> orderList = groupBuyOrderListDao.queryOrderListByTeamId(teamId);
        if (null == orderList || orderList.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return orderList.stream().map(o -> TeamMemberOrderEntity.builder()
                .userId(o.getUserId())
                .outTradeNo(o.getOutTradeNo())
                .orderId(o.getOrderId())
                .goodsId(o.getGoodsId())
                .goodsName(o.getGoodsName())
                .status(o.getStatus())
                .couponId(o.getCouponId())
                .payPrice(o.getPayPrice())
                .couponDiscountPrice(o.getCouponDiscountPrice())
                .build()).collect(java.util.stream.Collectors.toList());
    }

    private void useCouponIfNecessary(String userId, GroupBuyOrderList orderRecord) {
        if (StringUtils.isBlank(orderRecord.getCouponId())) {
            return;
        }

        int useCount = marketingDao.useUserCoupon(userId, orderRecord.getCouponId(), orderRecord.getOutTradeNo());
        if (useCount == 1) {
            return;
        }

        UserCoupon userCoupon = marketingDao.queryUserCoupon(userId, orderRecord.getCouponId());
        if (null != userCoupon
                && "USED".equals(userCoupon.getStatus())
                && orderRecord.getOutTradeNo().equals(userCoupon.getUsedOrderId())) {
            return;
        }

        throw new AppException(ResponseCode.E0208);
    }

    private void releaseCouponIfNecessary(String userId, GroupBuyOrderList orderRecord) {
        if (StringUtils.isBlank(orderRecord.getCouponId())) {
            return;
        }

        int releaseCount = marketingDao.releaseUserCoupon(userId, orderRecord.getCouponId(), orderRecord.getOutTradeNo());
        if (releaseCount == 1) {
            return;
        }

        UserCoupon userCoupon = marketingDao.queryUserCoupon(userId, orderRecord.getCouponId());
        if (null != userCoupon
                && "AVAILABLE".equals(userCoupon.getStatus())
                && StringUtils.isBlank(userCoupon.getLockOrderId())) {
            return;
        }

        throw new AppException(ResponseCode.E0208);
    }

    @Override
    public int refreshMockInProgressTeamValidity(java.util.Date validEndTime) {
        return groupBuyOrderDao.refreshMockInProgressTeamValidity(validEndTime);
    }

    @Override
    public int refreshMockOrderListEndTime(java.util.Date endTime) {
        return groupBuyOrderListDao.refreshMockOrderListEndTime(endTime);
    }

    @Override
    public int countMockInProgressTeams() {
        Integer count = groupBuyOrderDao.countMockInProgressTeams();
        return count == null ? 0 : count;
    }

}
