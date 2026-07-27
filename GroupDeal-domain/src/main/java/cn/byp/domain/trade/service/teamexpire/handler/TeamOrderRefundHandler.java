package cn.byp.domain.trade.service.teamexpire.handler;

import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.domain.trade.model.entity.TeamMemberOrderEntity;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 责任链 - 第四步：标记订单退款
 * <p>
 * 将团内所有成员的订单标记为退款状态。
 * - 未支付订单（status=0）：标记为已退款
 * - 已支付订单（status=1）：标记为已退款
 */
@Slf4j
@Component
public class TeamOrderRefundHandler implements ILogicHandler<TeamExpireContext, TeamExpireContext, String> {

    @Resource
    private IRefundOrderRepository refundOrderRepository;

    @Override
    public String apply(TeamExpireContext context, TeamExpireContext dynamicContext) {
        List<TeamMemberOrderEntity> members = context.getMembers();
        if (null == members || members.isEmpty()) {
            log.info("拼团到期-无成员需要退款 teamId:{}", context.getTeamId());
            return null;
        }

        int refundCount = 0;
        for (TeamMemberOrderEntity member : members) {
            try {
                if (null != member.getStatus() && member.getStatus() == 1) {
                    // 已支付订单退款
                    refundOrderRepository.markPaidOrderRefunded(member.getUserId(), member.getOutTradeNo());
                } else {
                    // 未支付订单退款
                    refundOrderRepository.markNoPayOrderRefunded(member.getUserId(), member.getOutTradeNo());
                }
                refundCount++;
            } catch (Exception e) {
                log.error("拼团到期-订单退款失败 userId:{} outTradeNo:{}", member.getUserId(), member.getOutTradeNo(), e);
            }
        }
        context.setOrdersRefunded(true);
        log.info("拼团到期-订单退款完成 teamId:{} refundCount:{}", context.getTeamId(), refundCount);
        return null; // 继续下一步
    }

}
