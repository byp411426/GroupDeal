package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import cn.byp.domain.social.service.ISocialService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 站内通知渠道
 * <p>
 * 复用社交域的 {@link ISocialService#sendNotification} 写入站内通知表。
 */
@Component
public class InAppNotificationChannel extends AbstractNotificationChannelService {

    @Resource
    private ISocialService socialService;

    @Override
    public String getChannelCode() {
        return "IN_APP";
    }

    @Override
    protected boolean doSend(NotificationDispatchEntity entity) {
        return socialService.sendNotification(
                entity.getUserId(),
                entity.getTitle(),
                entity.getContent(),
                entity.getNotificationType(),
                entity.getBizId());
    }

}
