package cn.byp.trigger.service;

import cn.byp.api.dto.RefundOrderRequestDTO;
import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.domain.trade.service.IRefundOrderService;
import cn.byp.types.mq.RefundResultMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RefundOrderApplicationService implements IRefundOrderApplicationService {

    @Resource
    private IRefundOrderService refundOrderService;

    @Override
    public RefundResultEntity refundOrder(RefundOrderRequestDTO requestDTO) {
        return refundOrderService.refundOrder(RefundOrderCommandEntity.builder()
                .userId(requestDTO.getUserId())
                .outTradeNo(requestDTO.getOutTradeNo())
                .refundReason(requestDTO.getRefundReason())
                .operator(null == requestDTO.getOperator() ? "MANUAL_API" : requestDTO.getOperator())
                .triggerSource(requestDTO.getTriggerSource())
                .requestId(UUID.randomUUID().toString())
                .build());
    }

    @Override
    public int autoRefundTimeoutNoPayOrders(Integer limit) {
        return refundOrderService.autoRefundTimeoutNoPayOrders(limit);
    }

    @Override
    public void handlePayRefundResult(RefundResultMessage message) {
        refundOrderService.handlePayRefundResult(message);
    }

    @Override
    public void handleStockReverse(RefundStockRollbackMessage message) {
        refundOrderService.reverseStock(message);
    }

    @Override
    public int retryPendingRefundMessages(Integer limit) {
        return refundOrderService.retryPendingRefundMessages(limit);
    }
}
