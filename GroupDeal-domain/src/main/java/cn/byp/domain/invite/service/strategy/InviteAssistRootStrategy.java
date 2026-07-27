package cn.byp.domain.invite.service.strategy;

import cn.byp.domain.invite.adapter.repository.IInviteAssistRepository;
import cn.byp.domain.invite.model.entity.InviteAssistContext;
import cn.byp.domain.invite.model.valobj.UserTypeEnumVO;
import cn.byp.types.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.byp.types.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * 邀请助力策略树 - 根节点
 * <p>
 * 异步加载被邀请人数据，根据用户类型路由到对应的助力策略。
 * <ul>
 *   <li>新用户 → {@link NewUserAssistStrategy}</li>
 *   <li>VIP用户 → {@link VIPUserAssistStrategy}</li>
 *   <li>老用户 → {@link OldUserAssistStrategy}</li>
 * </ul>
 */
@Slf4j
@Component
public class InviteAssistRootStrategy extends AbstractMultiThreadStrategyRouter<InviteAssistContext, InviteAssistContext, String> {

    @Resource
    private IInviteAssistRepository repository;
    @Resource
    private NewUserAssistStrategy newUserAssistStrategy;
    @Resource
    private OldUserAssistStrategy oldUserAssistStrategy;
    @Resource
    private VIPUserAssistStrategy vipUserAssistStrategy;

    @Override
    protected void multiThread(InviteAssistContext requestParameter, InviteAssistContext dynamicContext)
            throws ExecutionException, InterruptedException, TimeoutException {
        // 异步加载被邀请人数据
        String inviteeUserId = requestParameter.getInviteeUserId();
        Integer groupBuyCount = repository.queryUserGroupBuyCount(inviteeUserId);
        requestParameter.setInviteeGroupBuyCount(null != groupBuyCount ? groupBuyCount : 0);

        // 判断用户类型：0次拼团=新用户，>=10次=VIP，其他=老用户
        if (requestParameter.getInviteeGroupBuyCount() == 0) {
            requestParameter.setUserType(UserTypeEnumVO.NEW_USER);
        } else if (requestParameter.getInviteeGroupBuyCount() >= 10) {
            requestParameter.setUserType(UserTypeEnumVO.VIP_USER);
        } else {
            requestParameter.setUserType(UserTypeEnumVO.OLD_USER);
        }

        log.info("邀请助力-策略树根节点 加载用户数据 inviteeUserId:{} count:{} userType:{}",
                inviteeUserId, requestParameter.getInviteeGroupBuyCount(),
                requestParameter.getUserType().getCode());
    }

    @Override
    protected String doApply(InviteAssistContext requestParameter, InviteAssistContext dynamicContext) throws Exception {
        // 检查是否已经助力过
        if (repository.hasAssisted(requestParameter.getInviterUserId(),
                requestParameter.getInviteeUserId(), requestParameter.getTeamId())) {
            log.info("邀请助力-重复助力 inviter:{} invitee:{} teamId:{}",
                    requestParameter.getInviterUserId(), requestParameter.getInviteeUserId(),
                    requestParameter.getTeamId());
            return "duplicate assist";
        }

        // 路由到对应的策略节点
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<InviteAssistContext, InviteAssistContext, String> get(
            InviteAssistContext requestParameter, InviteAssistContext dynamicContext) {
        UserTypeEnumVO userType = requestParameter.getUserType();
        if (null == userType) {
            return oldUserAssistStrategy; // 默认走老用户策略
        }
        return switch (userType) {
            case NEW_USER -> newUserAssistStrategy;
            case VIP_USER -> vipUserAssistStrategy;
            case OLD_USER -> oldUserAssistStrategy;
        };
    }

}
