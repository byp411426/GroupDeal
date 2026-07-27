package cn.byp.domain.notification.service.channel;

import cn.byp.domain.notification.model.valobj.NotificationChannelEnumVO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 通知渠道策略工厂
 * <p>
 * 使用 {@link EnumMap} 管理所有通知渠道策略，
 * 通过渠道编码快速获取对应的渠道服务。
 * <p>
 * 设计模式：策略模式 + 工厂模式
 */
@Slf4j
@Component
public class NotificationChannelFactory {

    private final Map<NotificationChannelEnumVO, INotificationChannelService> channelMap =
            new EnumMap<>(NotificationChannelEnumVO.class);

    @Resource
    private List<INotificationChannelService> channelServices;

    @PostConstruct
    public void init() {
        for (INotificationChannelService service : channelServices) {
            NotificationChannelEnumVO channel = matchChannel(service.getChannelCode());
            if (null != channel) {
                channelMap.put(channel, service);
                log.info("通知渠道工厂-注册渠道 {} -> {}", channel.getCode(), service.getClass().getSimpleName());
            }
        }
    }

    /**
     * 根据渠道枚举获取策略
     */
    public INotificationChannelService getChannelService(NotificationChannelEnumVO channel) {
        return channelMap.get(channel);
    }

    /**
     * 获取所有已注册的渠道
     */
    public Map<NotificationChannelEnumVO, INotificationChannelService> getAllChannels() {
        return channelMap;
    }

    private NotificationChannelEnumVO matchChannel(String code) {
        for (NotificationChannelEnumVO channel : NotificationChannelEnumVO.values()) {
            if (channel.getCode().equals(code)) {
                return channel;
            }
        }
        return null;
    }

}
