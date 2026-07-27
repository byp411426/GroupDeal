package cn.byp.trigger.kafka;

import cn.byp.domain.dashboard.service.IDashboardService;
import cn.byp.types.mq.UserBehaviorKafkaConstants;
import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 用户行为埋点 Kafka 消费者 - 看板聚合
 */
@Slf4j
@Component
public class UserBehaviorKafkaListener {

    @Resource
    private IDashboardService dashboardService;

    @KafkaListener(topics = UserBehaviorKafkaConstants.TOPIC,
            groupId = UserBehaviorKafkaConstants.GROUP_DASHBOARD)
    public void onMessage(String messageBody) {
        try {
            UserBehaviorMessage message = JSON.parseObject(messageBody, UserBehaviorMessage.class);
            if (message == null) {
                return;
            }
            dashboardService.recordBehavior(message);
            log.debug("看板聚合-消费行为消息 userId:{} type:{} merchantId:{} shopId:{}",
                    message.getUserId(), message.getBehaviorType(), message.getMerchantId(), message.getShopId());
        } catch (Exception e) {
            log.error("看板聚合-消费失败 message:{}", messageBody, e);
        }
    }

}
