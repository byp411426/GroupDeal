package cn.byp.domain.notification.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知渠道枚举
 */
@Getter
@AllArgsConstructor
public enum NotificationChannelEnumVO {

    IN_APP("IN_APP", "站内通知"),
    SMS("SMS", "短信通知"),
    EMAIL("EMAIL", "邮件通知"),
    WEBSOCKET("WEBSOCKET", "WebSocket推送");

    private final String code;
    private final String desc;

}
