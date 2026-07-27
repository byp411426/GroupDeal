package cn.byp.domain.invite.service;

import cn.byp.domain.invite.model.entity.InviteAssistContext;

/**
 * 邀请助力服务接口
 * <p>
 * 使用策略树模式根据用户类型执行不同的助力奖励策略。
 */
public interface IInviteAssistService {

    /**
     * 处理邀请助力
     *
     * @param context 助力上下文
     * @return 助力结果描述
     */
    String processAssist(InviteAssistContext context);

}
