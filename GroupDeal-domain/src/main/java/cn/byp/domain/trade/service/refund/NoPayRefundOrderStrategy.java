package cn.byp.domain.trade.service.refund;

import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.types.exception.AppException;
import cn.byp.types.mq.RefundStockRollbackMessage;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NoPayRefundOrderStrategy implements IRefundOrderStrategy {

    private final IRefundOrderRepository refundOrderRepository;

    public NoPayRefundOrderStrategy(IRefundOrderRepository refundOrderRepository) {
        this.refundOrderRepository = refundOrderRepository;
    }

    @Override
    public RefundSceneEnumVO refundScene() {
        return RefundSceneEnumVO.NO_PAY;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundResultEntity refundOrder(RefundOrderCommandEntity commandEntity, RefundOrderEntity refundOrderEntity) {
        boolean refunded = refundOrderRepository.markNoPayOrderRefunded(commandEntity.getUserId(), commandEntity.getOutTradeNo());
        if (!refunded) {
            throw new AppException("E0104", "未支付订单退单失败");
        }

        if (StringUtils.isNotBlank(refundOrderEntity.getCouponId())) {
            refundOrderRepository.releaseLockedCoupon(commandEntity.getUserId(), refundOrderEntity.getCouponId(), commandEntity.getOutTradeNo());
        }

        refundOrderRepository.reverseNoPayStock(refundOrderEntity.getTeamId());

        return RefundResultEntity.builder()
                .outTradeNo(commandEntity.getOutTradeNo())
                .refundScene(refundScene())
                .accepted(Boolean.TRUE)
                .refundStatus("NO_PAY_CANCELED")
                .refundStatusDesc("订单已取消")
                .message("未支付订单已退单并恢复锁单库存")
                .build();
    }

    @Override
    public void reverseStock(RefundStockRollbackMessage rollbackMessage) {
        refundOrderRepository.reverseNoPayStock(rollbackMessage.getTeamId());
    }
}
