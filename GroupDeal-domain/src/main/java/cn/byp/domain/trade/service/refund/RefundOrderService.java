package cn.byp.domain.trade.service.refund;

import cn.byp.domain.trade.adapter.port.IRefundOrderPort;
import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.RefundLocalMessageEntity;
import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.domain.trade.model.valobj.RefundMessageTypeEnumVO;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.domain.trade.service.IRefundOrderService;
import cn.byp.domain.trade.service.refund.factory.RefundOrderStrategyFactory;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import cn.byp.types.mq.RefundCommandMessage;
import cn.byp.types.mq.RefundResultMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;
import com.alibaba.fastjson.JSON;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class RefundOrderService implements IRefundOrderService {

    private final IRefundOrderRepository refundOrderRepository;
    private final RefundOrderStrategyFactory refundOrderStrategyFactory;
    private final IRefundOrderPort refundOrderPort;

    public RefundOrderService(IRefundOrderRepository refundOrderRepository,
                              RefundOrderStrategyFactory refundOrderStrategyFactory,
                              IRefundOrderPort refundOrderPort) {
        this.refundOrderRepository = refundOrderRepository;
        this.refundOrderStrategyFactory = refundOrderStrategyFactory;
        this.refundOrderPort = refundOrderPort;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundResultEntity refundOrder(RefundOrderCommandEntity commandEntity) {
        RefundOrderEntity refundOrderEntity = refundOrderRepository.queryRefundOrder(commandEntity.getUserId(), commandEntity.getOutTradeNo());
        if (null == refundOrderEntity) {
            throw new AppException(ResponseCode.E0104);
        }

        RefundSceneEnumVO refundScene = resolveScene(refundOrderEntity);
        IRefundOrderStrategy refundOrderStrategy = refundOrderStrategyFactory.getStrategy(refundScene);
        if (null == refundOrderStrategy) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "未匹配到退单策略");
        }

        return refundOrderStrategy.refundOrder(commandEntity, refundOrderEntity);
    }

    @Override
    public int autoRefundTimeoutNoPayOrders(Integer limit) {
        List<RefundOrderEntity> orderEntityList = refundOrderRepository.queryTimeoutNoPayRefundOrderList(limit);
        int successCount = 0;
        for (RefundOrderEntity refundOrderEntity : orderEntityList) {
            try {
                RefundResultEntity resultEntity = refundOrder(RefundOrderCommandEntity.builder()
                        .userId(refundOrderEntity.getUserId())
                        .outTradeNo(refundOrderEntity.getOutTradeNo())
                        .messageId(UUID.randomUUID().toString())
                        .requestId(UUID.randomUUID().toString())
                        .refundReason("超时未支付自动退单")
                        .operator("SYSTEM_JOB")
                        .triggerSource("TIMEOUT_AUTO_REFUND")
                        .build());
                if (Boolean.TRUE.equals(resultEntity.getAccepted())) {
                    successCount += 1;
                }
            } catch (Exception ignored) {
            }
        }
        return successCount;
    }

    @Override
    public void handlePayRefundResult(RefundResultMessage message) {
        if (null == message || StringUtils.isBlank(message.getCommandId())) {
            return;
        }

        if (!Boolean.TRUE.equals(message.getSuccess())) {
            refundOrderRepository.markRefundLocalMessageFail(message.getCommandId(),
                    StringUtils.defaultIfBlank(message.getFailReason(), "REFUND_FAIL"));
            return;
        }

        if (!Boolean.TRUE.equals(message.getNeedReverseStock())) {
            refundOrderRepository.markRefundLocalMessageConsumed(message.getCommandId());
            return;
        }

        refundOrderPort.sendStockRollbackMessage(RefundStockRollbackMessage.builder()
                .messageId(UUID.randomUUID().toString())
                .commandId(message.getCommandId())
                .orderId(message.getOrderId())
                .userId(message.getUserId())
                .activityId(message.getActivityId())
                .teamId(message.getTeamId())
                .goodsId(message.getGoodsId())
                .eventTime(null == message.getRefundTime() ? new Date() : message.getRefundTime())
                .reason("pay_refund_success")
                .build());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reverseStock(RefundStockRollbackMessage message) {
        if (null == message || StringUtils.isBlank(message.getCommandId())) {
            return;
        }

        RefundOrderEntity refundOrderEntity = refundOrderRepository.queryRefundOrder(message.getUserId(), message.getOrderId());
        if (null == refundOrderEntity) {
            refundOrderRepository.markRefundLocalMessageConsumed(message.getCommandId());
            return;
        }

        RefundSceneEnumVO refundScene = resolvePaidScene(refundOrderEntity);
        IRefundOrderStrategy strategy = refundOrderStrategyFactory.getStrategy(refundScene);
        if (null == strategy) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "未匹配到库存回补策略");
        }

        strategy.reverseStock(message);
        refundOrderRepository.markRefundLocalMessageConsumed(message.getCommandId());
    }

    @Override
    public int retryPendingRefundMessages(Integer limit) {
        List<RefundLocalMessageEntity> messageEntityList = refundOrderRepository.queryNeedRetryRefundLocalMessages(limit);
        int successCount = 0;
        for (RefundLocalMessageEntity messageEntity : messageEntityList) {
            if (RefundMessageTypeEnumVO.REFUND_COMMAND != messageEntity.getMessageType()) {
                continue;
            }

            try {
                RefundCommandMessage refundCommandMessage = JSON.parseObject(messageEntity.getMessageBody(), RefundCommandMessage.class);
                refundOrderPort.sendRefundCommand(refundCommandMessage);
                refundOrderRepository.markRefundLocalMessageSent(messageEntity.getMessageId());
                successCount += 1;
            } catch (Exception e) {
                int retryCount = (null == messageEntity.getRetryCount() ? 0 : messageEntity.getRetryCount()) + 1;
                if (retryCount >= 5) {
                    refundOrderRepository.markRefundLocalMessageFail(messageEntity.getMessageId(), e.getMessage());
                } else {
                    refundOrderRepository.markRefundLocalMessageRetry(messageEntity.getMessageId(),
                            new Date(System.currentTimeMillis() + retryCount * 30_000L), e.getMessage());
                }
            }
        }
        return successCount;
    }

    private RefundSceneEnumVO resolveScene(RefundOrderEntity refundOrderEntity) {
        Integer orderStatus = refundOrderEntity.getOrderStatus();
        if (null == orderStatus) {
            throw new AppException(ResponseCode.E0104);
        }
        if (0 == orderStatus) {
            return RefundSceneEnumVO.NO_PAY;
        }
        if (1 == orderStatus) {
            return resolvePaidScene(refundOrderEntity);
        }
        if (2 == orderStatus) {
            throw new AppException(ResponseCode.E0104);
        }
        throw new AppException(ResponseCode.UN_ERROR.getCode(), "当前订单状态不支持退单");
    }

    private RefundSceneEnumVO resolvePaidScene(RefundOrderEntity refundOrderEntity) {
        boolean teamFormed = isTeamFormed(refundOrderEntity);
        return teamFormed ? RefundSceneEnumVO.PAID_AND_FORMED : RefundSceneEnumVO.PAID_NOT_FORMED;
    }

    private boolean isTeamFormed(RefundOrderEntity refundOrderEntity) {
        if (null != refundOrderEntity.getTeamStatus() && refundOrderEntity.getTeamStatus() != 0) {
            return true;
        }
        return null != refundOrderEntity.getCompleteCount()
                && null != refundOrderEntity.getTargetCount()
                && refundOrderEntity.getCompleteCount() >= refundOrderEntity.getTargetCount();
    }
}
