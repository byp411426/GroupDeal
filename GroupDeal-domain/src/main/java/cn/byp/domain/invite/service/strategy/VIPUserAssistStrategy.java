package cn.byp.domain.invite.service.strategy;

import cn.byp.domain.invite.adapter.repository.IInviteAssistRepository;
import cn.byp.domain.invite.model.entity.InviteAssistContext;
import cn.byp.domain.invite.model.valobj.UserTypeEnumVO;
import cn.byp.types.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.byp.types.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * VIP用户助力策略
 * <p>
 * VIP用户助力奖励：100积分（最高奖励）
 */
@Slf4j
@Component
public class VIPUserAssistStrategy extends AbstractMultiThreadStrategyRouter<InviteAssistContext, InviteAssistContext, String> {

    private static final int REWARD_POINTS = 100;

    @Resource
    private IInviteAssistRepository repository;

    @Override
    protected void multiThread(InviteAssistContext requestParameter, InviteAssistContext dynamicContext) {
        // VIP用户策略无需额外异步加载
    }

    @Override
    public StrategyHandler<InviteAssistContext, InviteAssistContext, String> get(
            InviteAssistContext requestParameter, InviteAssistContext dynamicContext) {
        return null; // 叶子节点，无需路由
    }

    @Override
    protected String doApply(InviteAssistContext requestParameter, InviteAssistContext dynamicContext) throws Exception {
        repository.saveAssistRecord(
                requestParameter.getInviterUserId(),
                requestParameter.getInviteeUserId(),
                requestParameter.getTeamId(),
                UserTypeEnumVO.VIP_USER.getCode(),
                REWARD_POINTS);

        repository.updateInviterStats(requestParameter.getInviterUserId());

        requestParameter.setRewardPoints(REWARD_POINTS);
        requestParameter.setResultDesc("VIP用户助力成功，奖励" + REWARD_POINTS + "积分");

        log.info("邀请助力-VIP用户策略 inviter:{} invitee:{} reward:{}",
                requestParameter.getInviterUserId(), requestParameter.getInviteeUserId(), REWARD_POINTS);

        return requestParameter.getResultDesc();
    }

}
