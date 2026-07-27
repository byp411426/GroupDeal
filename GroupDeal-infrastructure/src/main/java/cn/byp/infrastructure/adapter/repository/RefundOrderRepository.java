package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.RefundApprovalEntity;
import cn.byp.domain.trade.model.entity.RefundLocalMessageEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;
import cn.byp.domain.trade.model.valobj.RefundApprovalStatusEnumVO;
import cn.byp.domain.trade.model.valobj.RefundMessageStatusEnumVO;
import cn.byp.domain.trade.model.valobj.RefundMessageTypeEnumVO;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.infrastructure.dao.IGroupBuyOrderDao;
import cn.byp.infrastructure.dao.IGroupBuyOrderListDao;
import cn.byp.infrastructure.dao.IMarketingDao;
import cn.byp.infrastructure.dao.IRefundApprovalDao;
import cn.byp.infrastructure.dao.IRefundLocalMessageDao;
import cn.byp.infrastructure.dao.po.GroupBuyOrder;
import cn.byp.infrastructure.dao.po.GroupBuyOrderList;
import cn.byp.infrastructure.dao.po.RefundApproval;
import cn.byp.infrastructure.dao.po.RefundLocalMessage;
import cn.byp.infrastructure.dao.po.UserCoupon;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Repository
public class RefundOrderRepository implements IRefundOrderRepository {

    @Resource
    private IGroupBuyOrderListDao groupBuyOrderListDao;
    @Resource
    private IGroupBuyOrderDao groupBuyOrderDao;
    @Resource
    private IMarketingDao marketingDao;
    @Resource
    private IRefundLocalMessageDao refundLocalMessageDao;
    @Resource
    private IRefundApprovalDao refundApprovalDao;

    @Override
    public RefundOrderEntity queryRefundOrder(String userId, String outTradeNo) {
        GroupBuyOrderList req = new GroupBuyOrderList();
        req.setUserId(userId);
        req.setOutTradeNo(outTradeNo);
        GroupBuyOrderList order = groupBuyOrderListDao.queryRefundOrderByOutTradeNo(req);
        if (null == order) {
            return null;
        }
        return RefundOrderEntity.builder()
                .userId(order.getUserId())
                .outTradeNo(order.getOutTradeNo())
                .orderId(order.getOrderId())
                .teamId(order.getTeamId())
                .activityId(order.getActivityId())
                .goodsId(order.getGoodsId())
                .orderStatus(order.getStatus())
                .teamStatus(order.getTeamStatus())
                .lockCount(order.getLockCount())
                .completeCount(order.getCompleteCount())
                .targetCount(order.getTargetCount())
                .payPrice(order.getPayPrice())
                .couponId(order.getCouponId())
                .createTime(order.getCreateTime())
                .outTradeTime(order.getOutTradeTime())
                .build();
    }

    @Override
    public List<RefundOrderEntity> queryTimeoutNoPayRefundOrderList(Integer limit) {
        Integer queryLimit = (null == limit || limit <= 0) ? 100 : limit;
        List<GroupBuyOrderList> timeoutOrderList = groupBuyOrderListDao.queryTimeoutUnpaidOrderList(queryLimit);
        if (timeoutOrderList.isEmpty()) {
            return new ArrayList<>();
        }

        List<RefundOrderEntity> result = new ArrayList<>();
        for (GroupBuyOrderList timeoutOrder : timeoutOrderList) {
            RefundOrderEntity refundOrderEntity = queryRefundOrder(timeoutOrder.getUserId(), timeoutOrder.getOutTradeNo());
            if (null != refundOrderEntity) {
                result.add(refundOrderEntity);
            }
        }
        return result;
    }

    @Override
    public boolean markNoPayOrderRefunded(String userId, String outTradeNo) {
        GroupBuyOrderList req = new GroupBuyOrderList();
        req.setUserId(userId);
        req.setOutTradeNo(outTradeNo);
        int updateCount = groupBuyOrderListDao.updateOrderStatus2REFUND(req);
        if (1 == updateCount) {
            return true;
        }
        RefundOrderEntity refundOrderEntity = queryRefundOrder(userId, outTradeNo);
        return null != refundOrderEntity && Integer.valueOf(2).equals(refundOrderEntity.getOrderStatus());
    }

    @Override
    public boolean reverseNoPayStock(String teamId) {
        if (StringUtils.isBlank(teamId)) {
            return true;
        }
        int updateCount = groupBuyOrderDao.updateSubtractionLockCount(teamId);
        if (1 == updateCount) {
            return true;
        }
        GroupBuyOrder groupBuyOrder = groupBuyOrderDao.queryGroupBuyTeamByTeamId(teamId);
        return null == groupBuyOrder || null == groupBuyOrder.getLockCount() || groupBuyOrder.getLockCount() <= 0;
    }

    @Override
    public boolean releaseLockedCoupon(String userId, String couponId, String outTradeNo) {
        int releaseCount = marketingDao.releaseUserCoupon(userId, couponId, outTradeNo);
        if (1 == releaseCount) {
            return true;
        }

        UserCoupon userCoupon = marketingDao.queryUserCoupon(userId, couponId);
        return null != userCoupon
                && "AVAILABLE".equals(userCoupon.getStatus())
                && StringUtils.isBlank(userCoupon.getLockOrderId());
    }

    @Override
    public boolean markPaidOrderRefunded(String userId, String outTradeNo) {
        GroupBuyOrderList req = new GroupBuyOrderList();
        req.setUserId(userId);
        req.setOutTradeNo(outTradeNo);
        int updateCount = groupBuyOrderListDao.updateOrderStatusPaid2REFUND(req);
        if (1 == updateCount) {
            return true;
        }
        RefundOrderEntity refundOrderEntity = queryRefundOrder(userId, outTradeNo);
        return null != refundOrderEntity && Integer.valueOf(2).equals(refundOrderEntity.getOrderStatus());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean reversePaidOrderStock(String teamId) {
        if (StringUtils.isBlank(teamId)) {
            return true;
        }
        groupBuyOrderDao.updateSubtractionLockCount(teamId);
        groupBuyOrderDao.updateSubtractionCompleteCount(teamId);
        groupBuyOrderDao.updateOrderStatus2IN_PROGRESS(teamId);
        return true;
    }

    @Override
    public RefundApprovalEntity queryRefundApproval(String userId, String outTradeNo) {
        RefundApproval refundApproval = refundApprovalDao.queryByUserIdAndOutTradeNo(userId, outTradeNo);
        if (null == refundApproval) {
            return null;
        }
        return RefundApprovalEntity.builder()
                .approvalId(refundApproval.getApprovalId())
                .userId(refundApproval.getUserId())
                .outTradeNo(refundApproval.getOutTradeNo())
                .orderId(refundApproval.getOrderId())
                .refundScene(RefundSceneEnumVO.valueOf(refundApproval.getRefundScene()))
                .approvalStatus(RefundApprovalStatusEnumVO.valueOf(refundApproval.getApprovalStatus()))
                .refundReason(refundApproval.getRefundReason())
                .approver(refundApproval.getApprover())
                .approvalNote(refundApproval.getApprovalNote())
                .createTime(refundApproval.getCreateTime())
                .updateTime(refundApproval.getUpdateTime())
                .build();
    }

    @Override
    public void saveRefundApproval(RefundApprovalEntity refundApprovalEntity) {
        refundApprovalDao.insertOrUpdatePending(RefundApproval.builder()
                .approvalId(refundApprovalEntity.getApprovalId())
                .userId(refundApprovalEntity.getUserId())
                .outTradeNo(refundApprovalEntity.getOutTradeNo())
                .orderId(refundApprovalEntity.getOrderId())
                .refundScene(refundApprovalEntity.getRefundScene().getCode())
                .approvalStatus(refundApprovalEntity.getApprovalStatus().getCode())
                .refundReason(refundApprovalEntity.getRefundReason())
                .approver(refundApprovalEntity.getApprover())
                .approvalNote(refundApprovalEntity.getApprovalNote())
                .build());
    }

    @Override
    public RefundLocalMessageEntity queryLatestRefundLocalMessage(String userId, String outTradeNo) {
        RefundLocalMessage message = refundLocalMessageDao.queryLatestRefundMessage(userId, outTradeNo);
        if (null == message) {
            return null;
        }
        return RefundLocalMessageEntity.builder()
                .messageId(message.getMessageId())
                .userId(message.getUserId())
                .outTradeNo(message.getOutTradeNo())
                .messageType(RefundMessageTypeEnumVO.valueOfCode(message.getMessageType()))
                .messageStatus(resolveMessageStatus(message.getMessageStatus()))
                .messageBody(message.getMessageBody())
                .retryCount(message.getRetryCount())
                .nextRetryTime(message.getNextRetryTime())
                .errorMsg(message.getErrorMsg())
                .build();
    }

    @Override
    public void saveRefundLocalMessage(RefundLocalMessageEntity messageEntity) {
        refundLocalMessageDao.insert(RefundLocalMessage.builder()
                .messageId(messageEntity.getMessageId())
                .userId(messageEntity.getUserId())
                .outTradeNo(messageEntity.getOutTradeNo())
                .messageType(messageEntity.getMessageType().getCode())
                .messageStatus(messageEntity.getMessageStatus().getCode())
                .messageBody(messageEntity.getMessageBody())
                .retryCount(messageEntity.getRetryCount())
                .nextRetryTime(messageEntity.getNextRetryTime())
                .errorMsg(messageEntity.getErrorMsg())
                .build());
    }

    @Override
    public boolean markRefundLocalMessageSent(String messageId) {
        return 1 == refundLocalMessageDao.updateMessageStatusSent(messageId);
    }

    @Override
    public boolean markRefundLocalMessageConsumed(String messageId) {
        return 1 == refundLocalMessageDao.updateMessageStatusConsumed(messageId);
    }

    @Override
    public boolean markRefundLocalMessageRetry(String messageId, Date nextRetryTime, String errorMsg) {
        return 1 == refundLocalMessageDao.updateMessageStatusRetry(messageId, nextRetryTime, errorMsg);
    }

    @Override
    public boolean markRefundLocalMessageFail(String messageId, String errorMsg) {
        return 1 == refundLocalMessageDao.updateMessageStatusFail(messageId, errorMsg);
    }

    @Override
    public List<RefundLocalMessageEntity> queryNeedRetryRefundLocalMessages(Integer limit) {
        Integer queryLimit = (null == limit || limit <= 0) ? 50 : limit;
        List<RefundLocalMessage> messageList = refundLocalMessageDao.queryNeedRetryMessageList(queryLimit);
        if (messageList.isEmpty()) {
            return new ArrayList<>();
        }

        List<RefundLocalMessageEntity> result = new ArrayList<>();
        for (RefundLocalMessage message : messageList) {
            result.add(RefundLocalMessageEntity.builder()
                    .messageId(message.getMessageId())
                    .userId(message.getUserId())
                    .outTradeNo(message.getOutTradeNo())
                    .messageType(RefundMessageTypeEnumVO.valueOfCode(message.getMessageType()))
                    .messageStatus(resolveMessageStatus(message.getMessageStatus()))
                    .messageBody(message.getMessageBody())
                    .retryCount(message.getRetryCount())
                    .nextRetryTime(message.getNextRetryTime())
                    .errorMsg(message.getErrorMsg())
                    .build());
        }
        return result;
    }

    private RefundMessageStatusEnumVO resolveMessageStatus(Integer status) {
        if (null == status) {
            return RefundMessageStatusEnumVO.INIT;
        }
        for (RefundMessageStatusEnumVO statusEnumVO : RefundMessageStatusEnumVO.values()) {
            if (statusEnumVO.getCode().equals(status)) {
                return statusEnumVO;
            }
        }
        return RefundMessageStatusEnumVO.INIT;
    }
}
