package cn.byp.trigger.listener;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import cn.byp.domain.notification.service.INotificationDispatchService;
import cn.byp.types.mq.NotificationDispatchMessage;
import cn.byp.types.mq.NotificationDispatchMqConstants;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 通知分发 MQ 监听器
 * <p>
 * 监听 Fanout 交换机的站内通知队列，接收通知消息后通过策略工厂分发。
 */
@Slf4j
@Component
public class NotificationDispatchListener {

    @Resource
    private INotificationDispatchService notificationDispatchService;

    @RabbitListener(queues = NotificationDispatchMqConstants.IN_APP_QUEUE)
    public void onInAppMessage(String messageBody) {
        try {
            NotificationDispatchMessage message = JSON.parseObject(messageBody, NotificationDispatchMessage.class);
            log.info("接收通知MQ[站内] userId:{} title:{}", message.getUserId(), message.getTitle());

            NotificationDispatchEntity entity = NotificationDispatchEntity.builder()
                    .messageId(message.getMessageId())
                    .userId(message.getUserId())
                    .title(message.getTitle())
                    .content(message.getContent())
                    .notificationType(message.getNotificationType())
                    .bizId(message.getBizId())
                    .build();

            notificationDispatchService.dispatchToChannel(entity, "IN_APP");
        } catch (Exception e) {
            log.error("通知MQ[站内]处理失败 message:{}", messageBody, e);
        }
    }

    @RabbitListener(queues = NotificationDispatchMqConstants.SMS_QUEUE)
    public void onSmsMessage(String messageBody) {
        try {
            NotificationDispatchMessage message = JSON.parseObject(messageBody, NotificationDispatchMessage.class);
            log.info("接收通知MQ[短信] userId:{}", message.getUserId());

            NotificationDispatchEntity entity = NotificationDispatchEntity.builder()
                    .messageId(message.getMessageId())
                    .userId(message.getUserId())
                    .title(message.getTitle())
                    .content(message.getContent())
                    .notificationType(message.getNotificationType())
                    .bizId(message.getBizId())
                    .build();

            notificationDispatchService.dispatchToChannel(entity, "SMS");
        } catch (Exception e) {
            log.error("通知MQ[短信]处理失败 message:{}", messageBody, e);
        }
    }

    @RabbitListener(queues = NotificationDispatchMqConstants.EMAIL_QUEUE)
    public void onEmailMessage(String messageBody) {
        try {
            NotificationDispatchMessage message = JSON.parseObject(messageBody, NotificationDispatchMessage.class);
            log.info("接收通知MQ[邮件] userId:{}", message.getUserId());

            NotificationDispatchEntity entity = NotificationDispatchEntity.builder()
                    .messageId(message.getMessageId())
                    .userId(message.getUserId())
                    .title(message.getTitle())
                    .content(message.getContent())
                    .notificationType(message.getNotificationType())
                    .bizId(message.getBizId())
                    .build();

            notificationDispatchService.dispatchToChannel(entity, "EMAIL");
        } catch (Exception e) {
            log.error("通知MQ[邮件]处理失败 message:{}", messageBody, e);
        }
    }

}
