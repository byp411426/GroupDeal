package cn.byp.domain.invite.service;

import cn.byp.domain.invite.model.entity.InviteAssistContext;
import cn.byp.domain.invite.service.strategy.InviteAssistRootStrategy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 邀请助力服务实现
 * <p>
 * 边界：增长营销规则树（新/老/VIP），不并入 social 好友域；见 docs/course/Domain_Boundary.md。
 * <p>
 * 通过策略树根节点 {@link InviteAssistRootStrategy} 执行助力流程，
 * 策略树会异步加载被邀请人数据，根据用户类型路由到不同的奖励策略。
 */
@Slf4j
@Service
public class InviteAssistService implements IInviteAssistService {

    @Resource
    private InviteAssistRootStrategy inviteAssistRootStrategy;

    @Override
    public String processAssist(InviteAssistContext context) {
        try {
            log.info("邀请助力-开始处理 inviter:{} invitee:{} teamId:{}",
                    context.getInviterUserId(), context.getInviteeUserId(), context.getTeamId());
            return inviteAssistRootStrategy.apply(context, context);
        } catch (Exception e) {
            log.error("邀请助力处理失败 inviter:{} invitee:{} teamId:{}",
                    context.getInviterUserId(), context.getInviteeUserId(), context.getTeamId(), e);
            return "助力处理失败: " + e.getMessage();
        }
    }

}
