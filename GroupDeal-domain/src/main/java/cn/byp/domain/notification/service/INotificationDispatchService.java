package cn.byp.domain.notification.service;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;

/**
 * 通知分发服务接口
 * <p>
 * 通过策略工厂将通知分发到多个渠道（站内信、短信、邮件、WebSocket）。
 */
public interface INotificationDispatchService {

    /**
     * 分发通知到所有渠道
     *
     * @param entity 通知实体
     * @return 全部渠道是否都发送成功
     */
    boolean dispatch(NotificationDispatchEntity entity);

    /**
     * 分发通知到指定渠道
     *
     * @param entity  通知实体
     * @param channel 渠道编码
     * @return 是否发送成功
     */
    boolean dispatchToChannel(NotificationDispatchEntity entity, String channel);

}
