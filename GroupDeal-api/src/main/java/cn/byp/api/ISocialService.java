package cn.byp.api;

import cn.byp.api.dto.*;
import cn.byp.api.response.Response;

import java.util.List;

/**
 * 社交服务 API 接口
 * <p>
 * 提供好友关系、站内通知、排行榜等社交功能的 HTTP 接口定义。
 */
public interface ISocialService {

    // ==================== 好友 ====================

    /**
     * 发送好友申请
     */
    Response<Boolean> sendFriendRequest(SendFriendRequestDTO requestDTO);

    /**
     * 处理好友申请（同意/拒绝）
     */
    Response<Boolean> handleFriendRequest(HandleFriendRequestDTO requestDTO);

    /**
     * 查询待处理的好友申请列表
     */
    Response<List<FriendRequestResponseDTO>> queryPendingRequests(String userId);

    /**
     * 查询好友列表
     */
    Response<List<FriendResponseDTO>> queryFriendList(String userId);

    /**
     * 删除好友
     */
    Response<Boolean> removeFriend(String userId, String friendUserId);

    // ==================== 通知 ====================

    /**
     * 查询通知列表
     *
     * @param userId 用户ID
     * @param isRead 已读状态：null=全部, 0=未读, 1=已读
     * @param limit  返回条数
     */
    Response<List<NotificationResponseDTO>> queryNotifications(String userId, Integer isRead, Integer limit);

    /**
     * 查询未读通知数量
     */
    Response<Integer> queryUnreadCount(String userId);

    /**
     * 标记单条通知已读
     */
    Response<Boolean> markNotificationRead(String notificationId);

    /**
     * 全部已读
     */
    Response<Boolean> markAllRead(String userId);

    // ==================== 排行榜 ====================

    /**
     * 查询全站排行榜 TopN
     *
     * @param rankingType 排行榜类型：group_buy_count / group_buy_amount / invite_count / friend_count
     * @param n           返回条数
     */
    Response<List<RankingItemDTO>> queryRanking(String rankingType, Integer n);

    /**
     * 查询好友排行榜 TopN
     */
    Response<List<RankingItemDTO>> queryFriendRanking(String userId, String rankingType, Integer n);

    /**
     * 查询用户在排行榜中的排名信息
     */
    Response<RankingItemDTO> queryUserRanking(String userId, String rankingType);

}
