package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * WebSocket 推送渠道
 * <p>
 * 通过 Redis Pub/Sub 向 WebSocket 服务推送消息，由 WebSocket 服务转发给在线用户。
 * 当前为模拟实现，实际项目可注入 RedisService 发布消息。
 */
@Slf4j
@Component
public class WebSocketNotificationChannel extends AbstractNotificationChannelService {

    @Override
    public String getChannelCode() {
        return "WEBSOCKET";
    }

    @Override
    protected boolean doSend(NotificationDispatchEntity entity) {
        // 模拟 WebSocket 推送
        log.info("[WEBSOCKET] 推送实时通知 userId:{} messageId:{} title:{}",
                entity.getUserId(), entity.getMessageId(), entity.getTitle());
        return true;
    }

}
