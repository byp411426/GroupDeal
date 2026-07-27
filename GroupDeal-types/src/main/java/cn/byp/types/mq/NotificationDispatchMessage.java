package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 通知分发消息
 * <p>
 * 通过 Fanout 交换机广播到所有通知渠道。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDispatchMessage {

    private String messageId;
    private String userId;
    private String title;
    private String content;
    /** 通知类型：FRIEND_REQUEST, TEAM_SUCCESS, TEAM_FAIL, REFUND_RESULT 等 */
    private String notificationType;
    /** 业务ID */
    private String bizId;
    /** 发送时间 */
    private Date sendTime;

}
