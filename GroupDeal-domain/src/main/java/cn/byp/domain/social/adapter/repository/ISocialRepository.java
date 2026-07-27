package cn.byp.domain.social.adapter.repository;

import cn.byp.domain.social.model.entity.FriendEntity;
import cn.byp.domain.social.model.entity.FriendRequestEntity;
import cn.byp.domain.social.model.entity.NotificationEntity;
import cn.byp.domain.social.model.entity.UserStatsEntity;

import java.util.List;

/**
 * 社交域仓库接口
 */
public interface ISocialRepository {

    // ==================== 好友关系 ====================

    boolean isFriend(String userId, String friendUserId);

    List<FriendEntity> queryFriendList(String userId);

    boolean addFriend(String userId, String friendUserId, String friendNickname);

    boolean removeFriend(String userId, String friendUserId);

    int queryFriendCount(String userId);

    /** 账号存在、启用且角色为普通消费者 USER。 */
    boolean isActiveConsumer(String userId);

    // ==================== 好友申请 ====================

    boolean saveFriendRequest(FriendRequestEntity entity);

    FriendRequestEntity queryFriendRequest(String requestId);

    List<FriendRequestEntity> queryPendingRequests(String toUserId);

    boolean updateRequestStatus(String requestId, Integer status);

    boolean hasPendingRequest(String fromUserId, String toUserId);

    // ==================== 通知 ====================

    boolean saveNotification(NotificationEntity entity);

    List<NotificationEntity> queryNotifications(String userId, Integer isRead, int limit);

    int countUnreadNotifications(String userId);

    boolean markNotificationRead(String notificationId);

    boolean markAllRead(String userId);

    // ==================== 用户统计 ====================

    UserStatsEntity queryUserStats(String userId);

    void initUserStats(String userId);

    boolean incrementGroupBuyCount(String userId);

    boolean incrementGroupBuyAmount(String userId, java.math.BigDecimal amount);

    boolean incrementInviteCount(String userId);

    void refreshFriendCount(String userId, int count);

    // ==================== 排行榜 ====================

    void updateRankingScore(String rankingType, String userId, double score);

    List<java.util.Map.Entry<String, Double>> queryRankingTopN(String rankingType, int n);

    List<java.util.Map.Entry<String, Double>> queryFriendRanking(String userId, String rankingType, int n);

    Double queryUserRankingScore(String rankingType, String userId);

    Long queryUserRanking(String rankingType, String userId);

}
