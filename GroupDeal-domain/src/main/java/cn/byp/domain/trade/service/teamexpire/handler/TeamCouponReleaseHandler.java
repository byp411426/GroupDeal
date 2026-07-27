package cn.byp.domain.trade.service.teamexpire.handler;

import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.domain.trade.model.entity.TeamMemberOrderEntity;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 责任链 - 第三步：释放锁定优惠券
 * <p>
 * 遍历团内所有成员，释放其锁定的优惠券。
 */
@Slf4j
@Component
public class TeamCouponReleaseHandler implements ILogicHandler<TeamExpireContext, TeamExpireContext, String> {

    @Resource
    private IRefundOrderRepository refundOrderRepository;

    @Override
    public String apply(TeamExpireContext context, TeamExpireContext dynamicContext) {
        List<TeamMemberOrderEntity> members = context.getMembers();
        if (null == members || members.isEmpty()) {
            log.info("拼团到期-无成员需要释放优惠券 teamId:{}", context.getTeamId());
            return null;
        }

        int releasedCount = 0;
        for (TeamMemberOrderEntity member : members) {
            if (StringUtils.isBlank(member.getCouponId())) {
                continue;
            }
            try {
                refundOrderRepository.releaseLockedCoupon(
                        member.getUserId(), member.getCouponId(), member.getOutTradeNo());
                releasedCount++;
            } catch (Exception e) {
                log.error("拼团到期-释放优惠券失败 userId:{} couponId:{} outTradeNo:{}",
                        member.getUserId(), member.getCouponId(), member.getOutTradeNo(), e);
            }
        }
        context.setCouponsReleased(true);
        log.info("拼团到期-优惠券释放完成 teamId:{} releasedCount:{}", context.getTeamId(), releasedCount);
        return null; // 继续下一步
    }

}
