package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 邮件通知渠道
 * <p>
 * 模拟邮件发送，实际项目可对接 Spring Mail / JavaMailSender。
 */
@Slf4j
@Component
public class EmailNotificationChannel extends AbstractNotificationChannelService {

    @Override
    public String getChannelCode() {
        return "EMAIL";
    }

    @Override
    protected boolean doSend(NotificationDispatchEntity entity) {
        // 模拟邮件发送
        log.info("[EMAIL] 发送邮件通知 userId:{} title:{}", entity.getUserId(), entity.getTitle());
        return true;
    }

}
