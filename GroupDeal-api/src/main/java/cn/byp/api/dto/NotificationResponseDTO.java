package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 通知响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationResponseDTO {

    private String notificationId;
    private String title;
    private String content;
    private String notificationType;
    private String bizId;
    private Integer isRead;
    private Date createTime;

}
