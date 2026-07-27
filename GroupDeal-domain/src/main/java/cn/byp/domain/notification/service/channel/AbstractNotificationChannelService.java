package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import lombok.extern.slf4j.Slf4j;

/**
 * 通知渠道策略 - 抽象模板
 * <p>
 * 提供通用的日志记录和异常处理，子类只需实现 {@link #doSend} 方法。
 */
@Slf4j
public abstract class AbstractNotificationChannelService implements INotificationChannelService {

    @Override
    public boolean send(NotificationDispatchEntity entity) {
        if (null == entity || null == entity.getUserId()) {
            log.warn("通知发送-参数为空 channel:{}", getChannelCode());
            return false;
        }
        try {
            boolean result = doSend(entity);
            log.info("通知发送-完成 channel:{} userId:{} title:{} result:{}",
                    getChannelCode(), entity.getUserId(), entity.getTitle(), result);
            return result;
        } catch (Exception e) {
            log.error("通知发送-异常 channel:{} userId:{}", getChannelCode(), entity.getUserId(), e);
            return false;
        }
    }

    /**
     * 子类实现具体发送逻辑
     */
    protected abstract boolean doSend(NotificationDispatchEntity entity);

}
