package cn.byp.trigger.service;

import cn.byp.api.dto.RefundOrderRequestDTO;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.types.mq.RefundResultMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;

public interface IRefundOrderApplicationService {

    RefundResultEntity refundOrder(RefundOrderRequestDTO requestDTO);

    int autoRefundTimeoutNoPayOrders(Integer limit);

    void handlePayRefundResult(RefundResultMessage message);

    void handleStockReverse(RefundStockRollbackMessage message);

    int retryPendingRefundMessages(Integer limit);
}
