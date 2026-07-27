package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 站内通知表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Notification {

    private Long id;
    private String notificationId;
    private String userId;
    private String title;
    private String content;
    private String notificationType;
    private String bizId;
    private Integer isRead;
    private Date createTime;

}
