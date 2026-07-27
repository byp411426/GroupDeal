package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.social.adapter.repository.ISocialRepository;
import cn.byp.domain.social.model.entity.FriendEntity;
import cn.byp.domain.social.model.entity.FriendRequestEntity;
import cn.byp.domain.social.model.entity.NotificationEntity;
import cn.byp.domain.social.model.entity.UserStatsEntity;
import cn.byp.infrastructure.dao.IFriendDao;
import cn.byp.infrastructure.dao.IFriendRequestDao;
import cn.byp.infrastructure.dao.INotificationDao;
import cn.byp.infrastructure.dao.IUserStatsDao;
import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.po.*;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 社交域仓库实现
 */
@Slf4j
@Repository
public class SocialRepository implements ISocialRepository {

    private static final String RANKING_KEY_PREFIX = "groupdeal:ranking:";

    @Resource
    private IFriendDao friendDao;
    @Resource
    private IFriendRequestDao friendRequestDao;
    @Resource
    private INotificationDao notificationDao;
    @Resource
    private IUserStatsDao userStatsDao;
    @Resource
    private IRedisService redisService;
    @Resource
    private IUserDao userDao;

    // ==================== 好友关系 ====================

    @Override
    public boolean isFriend(String userId, String friendUserId) {
        Friend friend = friendDao.queryByUserAndFriend(userId, friendUserId);
        return null != friend && friend.getStatus() != null && friend.getStatus() == 1;
    }

    @Override
    public List<FriendEntity> queryFriendList(String userId) {
        List<Friend> friends = friendDao.queryFriendList(userId);
        if (null == friends || friends.isEmpty()) {
            return Collections.emptyList();
        }
        return friends.stream().map(f -> FriendEntity.builder()
                .userId(f.getUserId())
                .friendUserId(f.getFriendUserId())
                .friendNickname(f.getNickname())
                .status(f.getStatus())
                .createTime(f.getCreateTime())
                .build()).collect(Collectors.toList());
    }

    @Override
    public boolean addFriend(String userId, String friendUserId, String friendNickname) {
        Friend friend = Friend.builder()
                .userId(userId)
                .friendUserId(friendUserId)
                .nickname(friendNickname)
                .status(1)
                .build();
        return friendDao.insertIgnore(friend) > 0;
    }

    @Override
    public boolean removeFriend(String userId, String friendUserId) {
        return friendDao.updateStatus(userId, friendUserId, 0) > 0;
    }

    @Override
    public int queryFriendCount(String userId) {
        return friendDao.countFriends(userId);
    }

    @Override
    public boolean isActiveConsumer(String userId) {
        User user = userDao.queryUserByUserId(userId);
        return user != null
                && Integer.valueOf(1).equals(user.getStatus())
                && "USER".equals(user.getRole());
    }

    // ==================== 好友申请 ====================

    @Override
    public boolean saveFriendRequest(FriendRequestEntity entity) {
        FriendRequest request = FriendRequest.builder()
                .requestId(entity.getRequestId())
                .fromUserId(entity.getFromUserId())
                .toUserId(entity.getToUserId())
                .message(entity.getMessage())
                .status(entity.getStatus())
                .build();
        return friendRequestDao.insert(request) > 0;
    }

    @Override
    public FriendRequestEntity queryFriendRequest(String requestId) {
        FriendRequest request = friendRequestDao.queryByRequestId(requestId);
        if (null == request) return null;
        return FriendRequestEntity.builder()
                .requestId(request.getRequestId())
                .fromUserId(request.getFromUserId())
                .toUserId(request.getToUserId())
                .message(request.getMessage())
                .status(request.getStatus())
                .createTime(request.getCreateTime())
                .build();
    }

    @Override
    public List<FriendRequestEntity> queryPendingRequests(String toUserId) {
        List<FriendRequest> requests = friendRequestDao.queryPendingByToUserId(toUserId);
        if (null == requests || requests.isEmpty()) {
            return Collections.emptyList();
        }
        return requests.stream().map(r -> FriendRequestEntity.builder()
                .requestId(r.getRequestId())
                .fromUserId(r.getFromUserId())
                .toUserId(r.getToUserId())
                .message(r.getMessage())
                .status(r.getStatus())
                .createTime(r.getCreateTime())
                .build()).collect(Collectors.toList());
    }

    @Override
    public boolean updateRequestStatus(String requestId, Integer status) {
        return friendRequestDao.updateStatus(requestId, status) > 0;
    }

    @Override
    public boolean hasPendingRequest(String fromUserId, String toUserId) {
        return null != friendRequestDao.queryPendingByFromAndTo(fromUserId, toUserId);
    }

    // ==================== 通知 ====================

    @Override
    public boolean saveNotification(NotificationEntity entity) {
        Notification notification = Notification.builder()
                .notificationId(entity.getNotificationId())
                .userId(entity.getUserId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .notificationType(entity.getNotificationType())
                .bizId(entity.getBizId())
                .isRead(0)
                .build();
        return notificationDao.insert(notification) > 0;
    }

    @Override
    public List<NotificationEntity> queryNotifications(String userId, Integer isRead, int limit) {
        List<Notification> notifications = notificationDao.queryByUserId(userId, isRead, limit);
        if (null == notifications || notifications.isEmpty()) {
            return Collections.emptyList();
        }
        return notifications.stream().map(n -> NotificationEntity.builder()
                .notificationId(n.getNotificationId())
                .userId(n.getUserId())
                .title(n.getTitle())
                .content(n.getContent())
                .notificationType(n.getNotificationType())
                .bizId(n.getBizId())
                .isRead(n.getIsRead())
                .createTime(n.getCreateTime())
                .build()).collect(Collectors.toList());
    }

    @Override
    public int countUnreadNotifications(String userId) {
        return notificationDao.countUnread(userId);
    }

    @Override
    public boolean markNotificationRead(String notificationId) {
        return notificationDao.markRead(notificationId) > 0;
    }

    @Override
    public boolean markAllRead(String userId) {
        return notificationDao.markAllRead(userId) > 0;
    }

    // ==================== 用户统计 ====================

    @Override
    public UserStatsEntity queryUserStats(String userId) {
        UserStats stats = userStatsDao.queryByUserId(userId);
        if (null == stats) return null;
        return UserStatsEntity.builder()
                .userId(stats.getUserId())
                .totalGroupBuyCount(stats.getTotalGroupBuyCount())
                .totalGroupBuyAmount(stats.getTotalGroupBuyAmount())
                .totalInviteCount(stats.getTotalInviteCount())
                .totalFriendCount(stats.getTotalFriendCount())
                .build();
    }

    @Override
    public void initUserStats(String userId) {
        UserStats stats = UserStats.builder().userId(userId).build();
        userStatsDao.insertIgnore(stats);
    }

    @Override
    public boolean incrementGroupBuyCount(String userId) {
        return userStatsDao.incrementGroupBuyCount(userId) > 0;
    }

    @Override
    public boolean incrementGroupBuyAmount(String userId, BigDecimal amount) {
        return userStatsDao.incrementGroupBuyAmount(userId, amount) > 0;
    }

    @Override
    public boolean incrementInviteCount(String userId) {
        return userStatsDao.incrementInviteCount(userId) > 0;
    }

    @Override
    public void refreshFriendCount(String userId, int count) {
        userStatsDao.updateFriendCount(userId, count);
    }

    // ==================== 排行榜 ====================

    @Override
    public void updateRankingScore(String rankingType, String userId, double score) {
        if (!isActiveConsumer(userId)) {
            return;
        }
        String key = RANKING_KEY_PREFIX + rankingType;
        redisService.addToScoredSortedSet(key, userId, score);
    }

    @Override
    public List<Map.Entry<String, Double>> queryRankingTopN(String rankingType, int n) {
        String key = RANKING_KEY_PREFIX + rankingType;
        Map<String, Double> map = redisService.getScoredSortedSetTopN(key, Math.max(n * 3, 100));
        if (null == map || map.isEmpty()) {
            return Collections.emptyList();
        }
        return map.entrySet().stream()
                .filter(entry -> isActiveConsumer(entry.getKey()))
                .limit(n)
                .collect(Collectors.toList());
    }

    @Override
    public List<Map.Entry<String, Double>> queryFriendRanking(String userId, String rankingType, int n) {
        List<FriendEntity> friends = queryFriendList(userId);
        if (!isActiveConsumer(userId) || friends.isEmpty()) {
            return Collections.emptyList();
        }

        String key = RANKING_KEY_PREFIX + rankingType;
        List<Map.Entry<String, Double>> result = new ArrayList<>();

        // 包含自己在内
        Double selfScore = redisService.getScoredSortedSetScore(key, userId);
        if (null != selfScore && isActiveConsumer(userId)) {
            result.add(new AbstractMap.SimpleEntry<>(userId, selfScore));
        }

        for (FriendEntity friend : friends) {
            Double score = redisService.getScoredSortedSetScore(key, friend.getFriendUserId());
            if (null != score && isActiveConsumer(friend.getFriendUserId())) {
                result.add(new AbstractMap.SimpleEntry<>(friend.getFriendUserId(), score));
            }
        }

        result.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        if (result.size() > n) {
            result = result.subList(0, n);
        }
        return result;
    }

    @Override
    public Double queryUserRankingScore(String rankingType, String userId) {
        if (!isActiveConsumer(userId)) return null;
        String key = RANKING_KEY_PREFIX + rankingType;
        return redisService.getScoredSortedSetScore(key, userId);
    }

    @Override
    public Long queryUserRanking(String rankingType, String userId) {
        if (!isActiveConsumer(userId)) return null;
        String key = RANKING_KEY_PREFIX + rankingType;
        return redisService.getScoredSortedSetRank(key, userId);
    }

}
