package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 短信通知渠道
 * <p>
 * 模拟短信发送，实际项目可对接阿里云短信/腾讯云短信等。
 */
@Slf4j
@Component
public class SmsNotificationChannel extends AbstractNotificationChannelService {

    @Override
    public String getChannelCode() {
        return "SMS";
    }

    @Override
    protected boolean doSend(NotificationDispatchEntity entity) {
        // 模拟短信发送
        log.info("[SMS] 发送短信通知 userId:{} content:{}", entity.getUserId(), entity.getContent());
        return true;
    }

}
