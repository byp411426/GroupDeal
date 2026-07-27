package cn.byp.domain.trade.service.teamexpire.handler;

import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 责任链 - 第二步：库存回补
 * <p>
 * 对未支付订单回补库存，对已支付订单也回补库存（退款场景）。
 */
@Slf4j
@Component
public class TeamStockReverseHandler implements ILogicHandler<TeamExpireContext, TeamExpireContext, String> {

    @Resource
    private IRefundOrderRepository refundOrderRepository;

    @Override
    public String apply(TeamExpireContext context, TeamExpireContext dynamicContext) {
        String teamId = context.getTeamId();
        try {
            // 回补未支付订单的锁单库存
            refundOrderRepository.reverseNoPayStock(teamId);
            // 回补已支付订单的库存
            refundOrderRepository.reversePaidOrderStock(teamId);
            context.setStockReversed(true);
            log.info("拼团到期-库存回补完成 teamId:{}", teamId);
        } catch (Exception e) {
            log.error("拼团到期-库存回补失败 teamId:{}", teamId, e);
        }
        return null; // 继续下一步
    }

}
