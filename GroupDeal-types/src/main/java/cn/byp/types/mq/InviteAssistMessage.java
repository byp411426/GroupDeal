package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 邀请助力消息
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InviteAssistMessage {

    private String messageId;
    /** 邀请人用户ID */
    private String inviterUserId;
    /** 被邀请人用户ID */
    private String inviteeUserId;
    /** 拼团组队ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;
    /** 助力时间 */
    private Date assistTime;

}
