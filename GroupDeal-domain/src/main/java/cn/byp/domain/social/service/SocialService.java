package cn.byp.domain.social.service;

import cn.byp.domain.social.adapter.repository.ISocialRepository;
import cn.byp.domain.social.model.entity.FriendEntity;
import cn.byp.domain.social.model.entity.FriendRequestEntity;
import cn.byp.domain.social.model.entity.NotificationEntity;
import cn.byp.domain.social.model.valobj.NotificationTypeEnumVO;
import cn.byp.domain.social.model.valobj.RequestStatusEnumVO;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * 社交域服务实现
 * <p>
 * 边界：好友关系、排行榜、站内信【业务内容】（见 docs/course/Domain_Boundary.md）。
 * 多通道投递（短信/邮件/WS）属于 notification 域；本类直接写站内信是历史耦合，后续应改为发事件由 notification InApp 通道落库。
 * 运营看板 dashboard 不属于本域。
 * <p>
 * 排行榜使用 Redis ZSet 实现实时排序。
 */
@Slf4j
@Service
public class SocialService implements ISocialService {

    @Resource
    private ISocialRepository repository;

    // ==================== 好友 ====================

    @Override
    public boolean sendFriendRequest(String fromUserId, String toUserId, String message) {
        if (StringUtils.isBlank(fromUserId) || StringUtils.isBlank(toUserId)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
        }
        if (fromUserId.equals(toUserId)) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "不能添加自己为好友");
        }
        if (!repository.isActiveConsumer(fromUserId)) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "仅普通用户可以使用好友功能");
        }
        if (!repository.isActiveConsumer(toUserId)) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "对方账号不存在或不是普通用户");
        }
        if (repository.isFriend(fromUserId, toUserId)) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "你们已经是好友了");
        }
        if (repository.hasPendingRequest(fromUserId, toUserId)) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "已发送过申请，请等待对方处理");
        }

        String requestId = SnowflakeIdGenerator.getInstance().nextIdStr();
        FriendRequestEntity requestEntity = FriendRequestEntity.builder()
                .requestId(requestId)
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .message(StringUtils.defaultIfBlank(message, "我是 " + fromUserId))
                .status(RequestStatusEnumVO.PENDING.getCode())
                .build();

        boolean saved = repository.saveFriendRequest(requestEntity);
        if (saved) {
            sendNotification(toUserId, "新的好友申请",
                    fromUserId + " 申请添加你为好友",
                    NotificationTypeEnumVO.FRIEND_REQUEST.getCode(), requestId);
        }
        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptFriendRequest(String requestId, String operatorUserId) {
        FriendRequestEntity request = repository.queryFriendRequest(requestId);
        if (null == request) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "好友申请不存在");
        }
        if (!operatorUserId.equals(request.getToUserId())) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "无权操作此申请");
        }
        if (!RequestStatusEnumVO.PENDING.getCode().equals(request.getStatus())) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "该申请已处理");
        }

        repository.updateRequestStatus(requestId, RequestStatusEnumVO.ACCEPTED.getCode());

        repository.addFriend(request.getFromUserId(), request.getToUserId(), null);
        repository.addFriend(request.getToUserId(), request.getFromUserId(), null);

        int fromCount = repository.queryFriendCount(request.getFromUserId());
        int toCount = repository.queryFriendCount(request.getToUserId());
        repository.refreshFriendCount(request.getFromUserId(), fromCount);
        repository.refreshFriendCount(request.getToUserId(), toCount);

        repository.updateRankingScore("friend_count", request.getFromUserId(), fromCount);
        repository.updateRankingScore("friend_count", request.getToUserId(), toCount);

        sendNotification(request.getFromUserId(), "好友申请已通过",
                operatorUserId + " 已通过你的好友申请",
                NotificationTypeEnumVO.FRIEND_ACCEPT.getCode(), requestId);

        return true;
    }

    @Override
    public boolean rejectFriendRequest(String requestId, String operatorUserId) {
        FriendRequestEntity request = repository.queryFriendRequest(requestId);
        if (null == request) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "好友申请不存在");
        }
        if (!operatorUserId.equals(request.getToUserId())) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "无权操作此申请");
        }
        return repository.updateRequestStatus(requestId, RequestStatusEnumVO.REJECTED.getCode());
    }

    @Override
    public List<FriendRequestEntity> queryPendingRequests(String userId) {
        if (!repository.isActiveConsumer(userId)) {
            return Collections.emptyList();
        }
        return repository.queryPendingRequests(userId);
    }

    @Override
    public List<FriendEntity> queryFriendList(String userId) {
        if (!repository.isActiveConsumer(userId)) {
            return Collections.emptyList();
        }
        return repository.queryFriendList(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeFriend(String userId, String friendUserId) {
        boolean r1 = repository.removeFriend(userId, friendUserId);
        boolean r2 = repository.removeFriend(friendUserId, userId);

        if (r1 || r2) {
            int count = repository.queryFriendCount(userId);
            repository.refreshFriendCount(userId, count);
            repository.updateRankingScore("friend_count", userId, count);
        }
        return true;
    }

    @Override
    public int queryFriendCount(String userId) {
        return repository.queryFriendCount(userId);
    }

    // ==================== 通知 ====================

    @Override
    public boolean sendNotification(String userId, String title, String content, String type, String bizId) {
        NotificationEntity entity = NotificationEntity.builder()
                .notificationId(SnowflakeIdGenerator.getInstance().nextIdStr())
                .userId(userId)
                .title(title)
                .content(content)
                .notificationType(type)
                .bizId(bizId)
                .isRead(0)
                .build();
        return repository.saveNotification(entity);
    }

    @Override
    public List<NotificationEntity> queryNotifications(String userId, Integer isRead, int limit) {
        return repository.queryNotifications(userId, isRead, limit);
    }

    @Override
    public int countUnreadNotifications(String userId) {
        return repository.countUnreadNotifications(userId);
    }

    @Override
    public boolean markNotificationRead(String notificationId) {
        return repository.markNotificationRead(notificationId);
    }

    @Override
    public boolean markAllRead(String userId) {
        return repository.markAllRead(userId);
    }

    // ==================== 排行榜 ====================

    @Override
    public List<Map<String, Object>> queryRankingTopN(String rankingType, int n) {
        List<Map.Entry<String, Double>> entries = repository.queryRankingTopN(rankingType, Math.min(n, 100));
        return buildRankingResult(entries, rankingType, 1);
    }

    @Override
    public List<Map<String, Object>> queryFriendRanking(String userId, String rankingType, int n) {
        List<Map.Entry<String, Double>> entries = repository.queryFriendRanking(userId, rankingType, Math.min(n, 100));
        return buildRankingResult(entries, rankingType, 1);
    }

    @Override
    public Map<String, Object> queryUserRankingInfo(String userId, String rankingType) {
        Double score = repository.queryUserRankingScore(rankingType, userId);
        Long rank = repository.queryUserRanking(rankingType, userId);
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("rankingType", rankingType);
        result.put("score", score == null ? 0 : score);
        // revRank是0-based，列表中rank是1-based，统一为1-based
        result.put("rank", rank == null ? -1 : rank + 1);
        return result;
    }

    @Override
    public void onTeamSuccess(String userId, BigDecimal amount) {
        if (StringUtils.isBlank(userId)) return;
        repository.initUserStats(userId);
        repository.incrementGroupBuyCount(userId);
        if (null != amount && amount.compareTo(BigDecimal.ZERO) > 0) {
            repository.incrementGroupBuyAmount(userId, amount);
        }
        // 刷新 Redis 排行榜
        refreshRankingForUser(userId);
        log.info("成团事件更新排行榜 userId:{} amount:{}", userId, amount);
    }

    @Override
    public void onInviteSuccess(String userId) {
        if (StringUtils.isBlank(userId)) return;
        repository.initUserStats(userId);
        repository.incrementInviteCount(userId);
        refreshRankingForUser(userId);
        log.info("邀请事件更新排行榜 userId:{}", userId);
    }

    private void refreshRankingForUser(String userId) {
        var stats = repository.queryUserStats(userId);
        if (null == stats) return;
        repository.updateRankingScore("group_buy_count", userId,
                null == stats.getTotalGroupBuyCount() ? 0 : stats.getTotalGroupBuyCount());
        repository.updateRankingScore("group_buy_amount", userId,
                null == stats.getTotalGroupBuyAmount() ? 0 : stats.getTotalGroupBuyAmount().doubleValue());
        repository.updateRankingScore("invite_count", userId,
                null == stats.getTotalInviteCount() ? 0 : stats.getTotalInviteCount());
        repository.updateRankingScore("friend_count", userId,
                null == stats.getTotalFriendCount() ? 0 : stats.getTotalFriendCount());
    }

    private List<Map<String, Object>> buildRankingResult(List<Map.Entry<String, Double>> entries,
                                                          String rankingType, int startRank) {
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = startRank;
        for (Map.Entry<String, Double> entry : entries) {
            Map<String, Object> item = new HashMap<>();
            item.put("rank", rank++);
            item.put("userId", entry.getKey());
            item.put("score", entry.getValue());
            item.put("rankingType", rankingType);
            result.add(item);
        }
        return result;
    }

}
