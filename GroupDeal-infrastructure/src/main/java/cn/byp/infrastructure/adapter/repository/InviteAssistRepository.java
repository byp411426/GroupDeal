package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.invite.adapter.repository.IInviteAssistRepository;
import cn.byp.infrastructure.dao.IInviteAssistDao;
import cn.byp.infrastructure.dao.IUserStatsDao;
import cn.byp.infrastructure.dao.po.InviteAssistRecord;
import cn.byp.infrastructure.dao.po.UserStats;
import cn.byp.infrastructure.redis.IRedisService;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.domain.invite.model.valobj.AssistStatusEnumVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 邀请助力仓库实现
 * <p>
 * 使用 IUserStatsDao 查询用户拼团次数判断新老用户，
 * 使用 IInviteAssistDao 持久化助力记录，
 * 使用 IRedisService 更新邀请排行榜。
 */
@Slf4j
@Repository
public class InviteAssistRepository implements IInviteAssistRepository {

    private static final String RANKING_KEY_PREFIX = "groupdeal:ranking:";
    private static final String RANKING_INVITE = "invite_count";

    @Resource
    private IInviteAssistDao inviteAssistDao;
    @Resource
    private IUserStatsDao userStatsDao;
    @Resource
    private IRedisService redisService;

    @Override
    public Integer queryUserGroupBuyCount(String userId) {
        UserStats stats = userStatsDao.queryByUserId(userId);
        if (null == stats || null == stats.getTotalGroupBuyCount()) {
            return 0;
        }
        return stats.getTotalGroupBuyCount();
    }

    @Override
    public boolean hasAssisted(String inviterUserId, String inviteeUserId, String teamId) {
        InviteAssistRecord record = inviteAssistDao.queryByInviterAndInvitee(inviterUserId, inviteeUserId, teamId);
        return null != record;
    }

    @Override
    public boolean saveAssistRecord(String inviterUserId, String inviteeUserId, String teamId,
                                    String userType, int rewardPoints) {
        InviteAssistRecord record = InviteAssistRecord.builder()
                .recordId(SnowflakeIdGenerator.getInstance().nextIdStr())
                .inviterUserId(inviterUserId)
                .inviteeUserId(inviteeUserId)
                .teamId(teamId)
                .userType(userType)
                .rewardPoints(rewardPoints)
                .status(AssistStatusEnumVO.SUCCESS.getCode())
                .build();
        return inviteAssistDao.insert(record) > 0;
    }

    @Override
    public void updateInviterStats(String inviterUserId) {
        // 初始化用户统计（如果不存在）
        userStatsDao.insertIgnore(UserStats.builder()
                .userId(inviterUserId).build());
        // 邀请次数 +1
        userStatsDao.incrementInviteCount(inviterUserId);
        // 刷新 Redis 排行榜
        UserStats stats = userStatsDao.queryByUserId(inviterUserId);
        if (null != stats && null != stats.getTotalInviteCount()) {
            redisService.addToScoredSortedSet(RANKING_KEY_PREFIX + RANKING_INVITE,
                    inviterUserId, stats.getTotalInviteCount());
        }
        log.info("邀请助力-更新邀请人统计 userId:{} inviteCount:{}",
                inviterUserId, null != stats ? stats.getTotalInviteCount() : 0);
    }

}
