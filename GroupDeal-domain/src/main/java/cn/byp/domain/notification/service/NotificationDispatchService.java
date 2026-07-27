package cn.byp.domain.notification.service;

import cn.byp.domain.notification.model.entity.NotificationDispatchEntity;
import cn.byp.domain.notification.model.valobj.NotificationChannelEnumVO;
import cn.byp.domain.notification.service.channel.INotificationChannelService;
import cn.byp.domain.notification.service.channel.NotificationChannelFactory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 通知分发服务实现
 * <p>
 * 边界：只负责「怎么送到用户」的多通道投递（InApp/SMS/Email/WebSocket），不拥有好友等业务语义。
 * 社交业务内容由 social 域产生；详见 docs/course/Domain_Boundary.md。
 * <p>
 * 使用 {@link NotificationChannelFactory} 策略工厂将通知分发到多个渠道。
 */
@Slf4j
@Service
public class NotificationDispatchService implements INotificationDispatchService {

    @Resource
    private NotificationChannelFactory channelFactory;

    @Override
    public boolean dispatch(NotificationDispatchEntity entity) {
        Map<NotificationChannelEnumVO, INotificationChannelService> channels = channelFactory.getAllChannels();
        if (channels.isEmpty()) {
            log.warn("通知分发-无已注册渠道 userId:{}", entity.getUserId());
            return false;
        }

        boolean allSuccess = true;
        for (Map.Entry<NotificationChannelEnumVO, INotificationChannelService> entry : channels.entrySet()) {
            try {
                boolean success = entry.getValue().send(entity);
                if (!success) {
                    allSuccess = false;
                }
            } catch (Exception e) {
                log.error("通知分发-渠道异常 channel:{} userId:{}",
                        entry.getKey().getCode(), entity.getUserId(), e);
                allSuccess = false;
            }
        }

        log.info("通知分发-完成 userId:{} channels:{} allSuccess:{}",
                entity.getUserId(), channels.size(), allSuccess);
        return allSuccess;
    }

    @Override
    public boolean dispatchToChannel(NotificationDispatchEntity entity, String channelCode) {
        NotificationChannelEnumVO channel = null;
        for (NotificationChannelEnumVO c : NotificationChannelEnumVO.values()) {
            if (c.getCode().equals(channelCode)) {
                channel = c;
                break;
            }
        }
        if (null == channel) {
            log.warn("通知分发-未知渠道 channelCode:{}", channelCode);
            return false;
        }

        INotificationChannelService service = channelFactory.getChannelService(channel);
        if (null == service) {
            log.warn("通知分发-渠道未注册 channel:{}", channelCode);
            return false;
        }

        return service.send(entity);
    }

}
