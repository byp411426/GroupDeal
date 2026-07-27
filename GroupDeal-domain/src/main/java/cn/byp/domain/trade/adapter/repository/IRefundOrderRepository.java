package cn.byp.domain.trade.adapter.repository;

import cn.byp.domain.trade.model.entity.RefundLocalMessageEntity;
import cn.byp.domain.trade.model.entity.RefundApprovalEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;

import java.util.Date;
import java.util.List;

public interface IRefundOrderRepository {

    RefundOrderEntity queryRefundOrder(String userId, String outTradeNo);

    List<RefundOrderEntity> queryTimeoutNoPayRefundOrderList(Integer limit);

    boolean markNoPayOrderRefunded(String userId, String outTradeNo);

    boolean reverseNoPayStock(String teamId);

    boolean releaseLockedCoupon(String userId, String couponId, String outTradeNo);

    boolean markPaidOrderRefunded(String userId, String outTradeNo);

    boolean reversePaidOrderStock(String teamId);

    RefundApprovalEntity queryRefundApproval(String userId, String outTradeNo);

    void saveRefundApproval(RefundApprovalEntity refundApprovalEntity);

    RefundLocalMessageEntity queryLatestRefundLocalMessage(String userId, String outTradeNo);

    void saveRefundLocalMessage(RefundLocalMessageEntity messageEntity);

    boolean markRefundLocalMessageSent(String messageId);

    boolean markRefundLocalMessageConsumed(String messageId);

    boolean markRefundLocalMessageRetry(String messageId, Date nextRetryTime, String errorMsg);

    boolean markRefundLocalMessageFail(String messageId, String errorMsg);

    List<RefundLocalMessageEntity> queryNeedRetryRefundLocalMessages(Integer limit);
}
