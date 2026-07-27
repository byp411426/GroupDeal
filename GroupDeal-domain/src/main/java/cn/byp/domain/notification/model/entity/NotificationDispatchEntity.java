package cn.byp.domain.notification.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通知分发实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDispatchEntity {

    private String messageId;
    private String userId;
    private String title;
    private String content;
    private String notificationType;
    private String bizId;

}
