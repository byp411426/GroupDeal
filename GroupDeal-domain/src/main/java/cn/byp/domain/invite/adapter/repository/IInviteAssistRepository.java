package cn.byp.domain.invite.adapter.repository;

import cn.byp.domain.invite.model.entity.InviteAssistContext;

/**
 * 邀请助力仓库接口
 */
public interface IInviteAssistRepository {

    /** 查询用户拼团次数（判断新老用户） */
    Integer queryUserGroupBuyCount(String userId);

    /** 检查是否已经助力过 */
    boolean hasAssisted(String inviterUserId, String inviteeUserId, String teamId);

    /** 记录助力 */
    boolean saveAssistRecord(String inviterUserId, String inviteeUserId, String teamId, String userType, int rewardPoints);

    /** 更新邀请人统计和排行榜 */
    void updateInviterStats(String inviterUserId);

}
