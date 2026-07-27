package cn.byp.domain.social.service;

import cn.byp.domain.social.model.entity.FriendEntity;
import cn.byp.domain.social.model.entity.FriendRequestEntity;
import cn.byp.domain.social.model.entity.NotificationEntity;

import java.util.List;
import java.util.Map;

/**
 * 社交域服务接口
 */
public interface ISocialService {

    // ==================== 好友 ====================

    /**
     * 发送好友申请
     */
    boolean sendFriendRequest(String fromUserId, String toUserId, String message);

    /**
     * 同意好友申请
     */
    boolean acceptFriendRequest(String requestId, String operatorUserId);

    /**
     * 拒绝好友申请
     */
    boolean rejectFriendRequest(String requestId, String operatorUserId);

    /**
     * 查询待处理的好友申请
     */
    List<FriendRequestEntity> queryPendingRequests(String userId);

    /**
     * 查询好友列表
     */
    List<FriendEntity> queryFriendList(String userId);

    /**
     * 删除好友
     */
    boolean removeFriend(String userId, String friendUserId);

    /**
     * 查询好友数量
     */
    int queryFriendCount(String userId);

    // ==================== 通知 ====================

    /**
     * 发送站内通知
     */
    boolean sendNotification(String userId, String title, String content, String type, String bizId);

    /**
     * 查询通知列表
     */
    List<NotificationEntity> queryNotifications(String userId, Integer isRead, int limit);

    /**
     * 查询未读通知数
     */
    int countUnreadNotifications(String userId);

    /**
     * 标记通知已读
     */
    boolean markNotificationRead(String notificationId);

    /**
     * 全部已读
     */
    boolean markAllRead(String userId);

    // ==================== 排行榜 ====================

    /**
     * 查询全站排行榜 TopN
     */
    List<Map<String, Object>> queryRankingTopN(String rankingType, int n);

    /**
     * 查询好友排行榜 TopN
     */
    List<Map<String, Object>> queryFriendRanking(String userId, String rankingType, int n);

    /**
     * 查询用户在排行榜中的排名
     */
    Map<String, Object> queryUserRankingInfo(String userId, String rankingType);

    /**
     * 成团事件 - 更新排行榜和统计
     */
    void onTeamSuccess(String userId, java.math.BigDecimal amount);

    /**
     * 邀请事件 - 更新排行榜和统计
     */
    void onInviteSuccess(String userId);

}
