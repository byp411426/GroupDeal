package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;

/**
 * 通知渠道策略接口
 * <p>
 * 每个渠道（站内信、短信、邮件、WebSocket）实现此接口，
 * 由 {@link cn.byp.domain.notification.service.channel.NotificationChannelFactory} 统一管理。
 */
public interface INotificationChannelService {

    /**
     * 获取渠道编码
     */
    String getChannelCode();

    /**
     * 发送通知
     *
     * @param entity 通知实体
     * @return 是否发送成功
     */
    boolean send(NotificationDispatchEntity entity);

}
