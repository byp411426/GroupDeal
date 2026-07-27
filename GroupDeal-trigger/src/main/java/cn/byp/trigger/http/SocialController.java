package cn.byp.trigger.http;

import cn.byp.api.ISocialService;
import cn.byp.api.dto.*;
import cn.byp.api.response.Response;
import cn.byp.domain.social.model.entity.FriendEntity;
import cn.byp.domain.social.model.entity.FriendRequestEntity;
import cn.byp.domain.social.model.entity.NotificationEntity;
import cn.byp.domain.social.service.SocialService;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import cn.byp.trigger.service.AuthSessionService;

/**
 * 社交服务控制器
 * <p>
 * 提供好友关系、站内通知、排行榜等社交功能的 HTTP 接口。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/social/")
public class SocialController implements ISocialService {

    @Resource
    private SocialService socialService;

    @Resource
    private AuthSessionService authSessionService;

    @Resource
    private HttpServletRequest httpServletRequest;

    // ==================== 好友 ====================

    @RequestMapping(value = "send_friend_request", method = RequestMethod.POST)
    @Override
    public Response<Boolean> sendFriendRequest(@RequestBody SendFriendRequestDTO requestDTO) {
        try {
            log.info("发送好友申请 requestDTO:{}", JSON.toJSONString(requestDTO));
            if (!authenticated(requestDTO.getFromUserId())) {
                return deniedBoolean();
            }
            if (StringUtils.isBlank(requestDTO.getFromUserId()) || StringUtils.isBlank(requestDTO.getToUserId())) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            boolean result = socialService.sendFriendRequest(
                    requestDTO.getFromUserId(),
                    requestDTO.getToUserId(),
                    requestDTO.getMessage());
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (AppException e) {
            log.warn("发送好友申请业务异常:{}", JSON.toJSONString(requestDTO), e);
            return Response.<Boolean>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("发送好友申请失败:{}", JSON.toJSONString(requestDTO), e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "handle_friend_request", method = RequestMethod.POST)
    @Override
    public Response<Boolean> handleFriendRequest(@RequestBody HandleFriendRequestDTO requestDTO) {
        try {
            log.info("处理好友申请 requestDTO:{}", JSON.toJSONString(requestDTO));
            if (!authenticated(requestDTO.getUserId())) {
                return deniedBoolean();
            }
            if (StringUtils.isBlank(requestDTO.getRequestId()) || StringUtils.isBlank(requestDTO.getUserId())) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            boolean result;
            if (Boolean.TRUE.equals(requestDTO.getAccept())) {
                result = socialService.acceptFriendRequest(requestDTO.getRequestId(), requestDTO.getUserId());
            } else {
                result = socialService.rejectFriendRequest(requestDTO.getRequestId(), requestDTO.getUserId());
            }
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (AppException e) {
            log.warn("处理好友申请业务异常:{}", JSON.toJSONString(requestDTO), e);
            return Response.<Boolean>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("处理好友申请失败:{}", JSON.toJSONString(requestDTO), e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "pending_requests", method = RequestMethod.GET)
    @Override
    public Response<List<FriendRequestResponseDTO>> queryPendingRequests(@RequestParam("userId") String userId) {
        try {
            if (!authenticated(userId)) {
                return deniedList("登录状态已失效，请重新登录");
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<List<FriendRequestResponseDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            List<FriendRequestEntity> entities = socialService.queryPendingRequests(userId);
            List<FriendRequestResponseDTO> result = entities.stream().map(e -> FriendRequestResponseDTO.builder()
                    .requestId(e.getRequestId())
                    .fromUserId(e.getFromUserId())
                    .toUserId(e.getToUserId())
                    .message(e.getMessage())
                    .status(e.getStatus())
                    .statusDesc(buildRequestStatusDesc(e.getStatus()))
                    .createTime(e.getCreateTime())
                    .build()).collect(Collectors.toList());
            return Response.<List<FriendRequestResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询待处理好友申请失败 userId:{}", userId, e);
            return Response.<List<FriendRequestResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "friend_list", method = RequestMethod.GET)
    @Override
    public Response<List<FriendResponseDTO>> queryFriendList(@RequestParam("userId") String userId) {
        try {
            if (!authenticated(userId)) {
                return deniedList("登录状态已失效，请重新登录");
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<List<FriendResponseDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            List<FriendEntity> entities = socialService.queryFriendList(userId);
            List<FriendResponseDTO> result = entities.stream().map(e -> FriendResponseDTO.builder()
                    .friendUserId(e.getFriendUserId())
                    .friendNickname(e.getFriendNickname())
                    .becomeFriendTime(e.getCreateTime())
                    .build()).collect(Collectors.toList());
            return Response.<List<FriendResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询好友列表失败 userId:{}", userId, e);
            return Response.<List<FriendResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "remove_friend", method = RequestMethod.POST)
    @Override
    public Response<Boolean> removeFriend(@RequestParam("userId") String userId,
                                          @RequestParam("friendUserId") String friendUserId) {
        try {
            if (!authenticated(userId)) {
                return deniedBoolean();
            }
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(friendUserId)) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            boolean result = socialService.removeFriend(userId, friendUserId);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("删除好友失败 userId:{} friendUserId:{}", userId, friendUserId, e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    // ==================== 通知 ====================

    @RequestMapping(value = "notifications", method = RequestMethod.GET)
    @Override
    public Response<List<NotificationResponseDTO>> queryNotifications(@RequestParam("userId") String userId,
                                                                      @RequestParam(value = "isRead", required = false) Integer isRead,
                                                                      @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        try {
            if (!authenticated(userId)) {
                return deniedList("登录状态已失效，请重新登录");
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<List<NotificationResponseDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            int queryLimit = null != limit && limit > 0 ? Math.min(limit, 200) : 50;
            List<NotificationEntity> entities = socialService.queryNotifications(userId, isRead, queryLimit);
            List<NotificationResponseDTO> result = entities.stream().map(e -> NotificationResponseDTO.builder()
                    .notificationId(e.getNotificationId())
                    .title(e.getTitle())
                    .content(e.getContent())
                    .notificationType(e.getNotificationType())
                    .bizId(e.getBizId())
                    .isRead(e.getIsRead())
                    .createTime(e.getCreateTime())
                    .build()).collect(Collectors.toList());
            return Response.<List<NotificationResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询通知列表失败 userId:{}", userId, e);
            return Response.<List<NotificationResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "unread_count", method = RequestMethod.GET)
    @Override
    public Response<Integer> queryUnreadCount(@RequestParam("userId") String userId) {
        try {
            if (!authenticated(userId)) {
                return Response.<Integer>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("登录状态已失效，请重新登录")
                        .build();
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<Integer>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            int count = socialService.countUnreadNotifications(userId);
            return Response.<Integer>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(count)
                    .build();
        } catch (Exception e) {
            log.error("查询未读通知数失败 userId:{}", userId, e);
            return Response.<Integer>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "mark_read", method = RequestMethod.POST)
    @Override
    public Response<Boolean> markNotificationRead(@RequestParam("notificationId") String notificationId) {
        try {
            if (!authenticatedAny()) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("登录状态已失效，请重新登录")
                        .build();
            }
            if (StringUtils.isBlank(notificationId)) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            boolean result = socialService.markNotificationRead(notificationId);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("标记通知已读失败 notificationId:{}", notificationId, e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "mark_all_read", method = RequestMethod.POST)
    @Override
    public Response<Boolean> markAllRead(@RequestParam("userId") String userId) {
        try {
            if (!authenticated(userId)) {
                return deniedBoolean();
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            boolean result = socialService.markAllRead(userId);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("全部已读失败 userId:{}", userId, e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    // ==================== 排行榜 ====================

    @RequestMapping(value = "ranking", method = RequestMethod.GET)
    @Override
    public Response<List<RankingItemDTO>> queryRanking(@RequestParam("rankingType") String rankingType,
                                                       @RequestParam(value = "n", defaultValue = "50") Integer n) {
        try {
            if (!authenticatedAny()) {
                return Response.<List<RankingItemDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("请登录后查看全站榜")
                        .build();
            }
            if (StringUtils.isBlank(rankingType)) {
                return Response.<List<RankingItemDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            int queryN = null != n && n > 0 ? Math.min(n, 100) : 50;
            List<Map<String, Object>> rankingList = socialService.queryRankingTopN(rankingType, queryN);
            List<RankingItemDTO> result = rankingList.stream().map(m -> RankingItemDTO.builder()
                    .rank((Integer) m.get("rank"))
                    .userId((String) m.get("userId"))
                    .score((Double) m.get("score"))
                    .rankingType((String) m.get("rankingType"))
                    .build()).collect(Collectors.toList());
            return Response.<List<RankingItemDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询排行榜失败 rankingType:{}", rankingType, e);
            return Response.<List<RankingItemDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "friend_ranking", method = RequestMethod.GET)
    @Override
    public Response<List<RankingItemDTO>> queryFriendRanking(@RequestParam("userId") String userId,
                                                             @RequestParam("rankingType") String rankingType,
                                                             @RequestParam(value = "n", defaultValue = "50") Integer n) {
        try {
            if (!authenticated(userId)) {
                return Response.<List<RankingItemDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("登录状态已失效，请重新登录")
                        .build();
            }
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(rankingType)) {
                return Response.<List<RankingItemDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            int queryN = null != n && n > 0 ? Math.min(n, 100) : 50;
            List<Map<String, Object>> rankingList = socialService.queryFriendRanking(userId, rankingType, queryN);
            List<RankingItemDTO> result = rankingList.stream().map(m -> RankingItemDTO.builder()
                    .rank((Integer) m.get("rank"))
                    .userId((String) m.get("userId"))
                    .score((Double) m.get("score"))
                    .rankingType((String) m.get("rankingType"))
                    .build()).collect(Collectors.toList());
            return Response.<List<RankingItemDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询好友排行榜失败 userId:{} rankingType:{}", userId, rankingType, e);
            return Response.<List<RankingItemDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "user_ranking", method = RequestMethod.GET)
    @Override
    public Response<RankingItemDTO> queryUserRanking(@RequestParam("userId") String userId,
                                                     @RequestParam("rankingType") String rankingType) {
        try {
            if (!authenticated(userId)) {
                return Response.<RankingItemDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("登录状态已失效，请重新登录")
                        .build();
            }
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(rankingType)) {
                return Response.<RankingItemDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            Map<String, Object> info = socialService.queryUserRankingInfo(userId, rankingType);
            RankingItemDTO result = RankingItemDTO.builder()
                    .userId((String) info.get("userId"))
                    .rankingType((String) info.get("rankingType"))
                    .score((Double) info.get("score"))
                    .rank(((Number) info.get("rank")).intValue())
                    .build();
            return Response.<RankingItemDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询用户排名失败 userId:{} rankingType:{}", userId, rankingType, e);
            return Response.<RankingItemDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    // ==================== 私有方法 ====================

    private String buildRequestStatusDesc(Integer status) {
        if (null == status) return "未知";
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "已同意";
            case 2 -> "已拒绝";
            case 3 -> "已过期";
            default -> "未知";
        };
    }

    private boolean authenticated(String userId) {
        return httpServletRequest != null
                && authSessionService.matches(httpServletRequest.getHeader("X-Session-Token"), userId);
    }

    private boolean authenticatedAny() {
        return httpServletRequest != null
                && StringUtils.isNotBlank(authSessionService.resolve(
                httpServletRequest.getHeader("X-Session-Token")));
    }

    private Response<Boolean> deniedBoolean() {
        return Response.<Boolean>builder()
                .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                .info("登录状态已失效，请重新登录")
                .build();
    }

    private <T> Response<List<T>> deniedList(String info) {
        return Response.<List<T>>builder()
                .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                .info(info)
                .build();
    }

}
