package cn.byp.domain.trade.service.refund;

import cn.byp.domain.trade.adapter.port.IRefundOrderPort;
import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.RefundLocalMessageEntity;
import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.domain.trade.model.valobj.RefundMessageStatusEnumVO;
import cn.byp.domain.trade.model.valobj.RefundMessageTypeEnumVO;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.types.mq.RefundCommandMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;
import com.alibaba.fastjson.JSON;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.UUID;

@Component
public class PaidNotFormedRefundOrderStrategy implements IRefundOrderStrategy {

    private final IRefundOrderRepository refundOrderRepository;
    private final IRefundOrderPort refundOrderPort;

    public PaidNotFormedRefundOrderStrategy(IRefundOrderRepository refundOrderRepository, IRefundOrderPort refundOrderPort) {
        this.refundOrderRepository = refundOrderRepository;
        this.refundOrderPort = refundOrderPort;
    }

    @Override
    public RefundSceneEnumVO refundScene() {
        return RefundSceneEnumVO.PAID_NOT_FORMED;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundResultEntity refundOrder(RefundOrderCommandEntity commandEntity, RefundOrderEntity refundOrderEntity) {
        String commandId = StringUtils.defaultIfBlank(commandEntity.getMessageId(),
                StringUtils.defaultIfBlank(commandEntity.getRequestId(), UUID.randomUUID().toString()));

        RefundCommandMessage refundCommandMessage = RefundCommandMessage.builder()
                .messageId(commandId)
                .commandId(commandId)
                .orderId(refundOrderEntity.getOutTradeNo())
                .userId(commandEntity.getUserId())
                .refundAmount(refundOrderEntity.getPayPrice())
                .refundReason(StringUtils.defaultIfBlank(commandEntity.getRefundReason(), "拼团未成团退单"))
                .refundScene(refundScene().getCode())
                .needReverseStock(Boolean.TRUE)
                .activityId(refundOrderEntity.getActivityId())
                .teamId(refundOrderEntity.getTeamId())
                .goodsId(refundOrderEntity.getGoodsId())
                .source("GROUP_DEAL")
                .channel("GROUP_DEAL")
                .commandTime(new Date())
                .build();

        refundOrderRepository.saveRefundLocalMessage(RefundLocalMessageEntity.builder()
                .messageId(commandId)
                .userId(commandEntity.getUserId())
                .outTradeNo(commandEntity.getOutTradeNo())
                .messageType(RefundMessageTypeEnumVO.REFUND_COMMAND)
                .messageStatus(RefundMessageStatusEnumVO.INIT)
                .messageBody(JSON.toJSONString(refundCommandMessage))
                .retryCount(0)
                .nextRetryTime(new Date())
                .build());

        try {
            refundOrderPort.sendRefundCommand(refundCommandMessage);
            refundOrderRepository.markRefundLocalMessageSent(commandId);
        } catch (Exception e) {
            refundOrderRepository.markRefundLocalMessageRetry(commandId, new Date(System.currentTimeMillis() + 30_000L), e.getMessage());
        }

        return RefundResultEntity.builder()
                .outTradeNo(commandEntity.getOutTradeNo())
                .refundScene(refundScene())
                .accepted(Boolean.TRUE)
                .refundStatus("REFUND_PROCESSING")
                .refundStatusDesc("退款处理中")
                .message("已受理退款请求，等待支付系统异步退款")
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reverseStock(RefundStockRollbackMessage rollbackMessage) {
        refundOrderRepository.reversePaidOrderStock(rollbackMessage.getTeamId());
        refundOrderRepository.markPaidOrderRefunded(rollbackMessage.getUserId(), rollbackMessage.getOrderId());
    }
}
