package cn.byp.domain.trade.service;

import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.types.mq.RefundResultMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;

public interface IRefundOrderService {

    RefundResultEntity refundOrder(RefundOrderCommandEntity commandEntity);

    int autoRefundTimeoutNoPayOrders(Integer limit);

    void handlePayRefundResult(RefundResultMessage message);

    void reverseStock(RefundStockRollbackMessage message);

    int retryPendingRefundMessages(Integer limit);
}
