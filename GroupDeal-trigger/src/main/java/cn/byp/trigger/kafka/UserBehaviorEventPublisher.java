package cn.byp.trigger.kafka;

import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.TeamMemberOrderEntity;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.mq.UserBehaviorKafkaConstants;
import cn.byp.types.mq.UserBehaviorMessage;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 用户行为埋点事件发布器
 * <p>
 * 异步发送，任何异常只记日志，绝不影响业务主链路。
 */
@Slf4j
@Component
public class UserBehaviorEventPublisher {

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    @Resource
    private IGoodsRepository goodsRepository;

    @Resource
    private ITradeRepository tradeRepository;

    public void publish(String userId, String behaviorType, String goodsId,
                        Long activityId, String teamId, String source, String channel) {
        publishInternal(null, userId, behaviorType, goodsId, activityId, teamId, source, channel);
    }

    /**
     * 使用稳定业务事件键发布，支付回调、锁单和 MQ 重投时可由消费端幂等去重。
     */
    public void publishIdempotent(String eventKey, String userId, String behaviorType, String goodsId,
                                  Long activityId, String teamId, String source, String channel) {
        publishInternal(eventKey, userId, behaviorType, goodsId, activityId, teamId, source, channel);
    }

    private void publishInternal(String eventKey, String userId, String behaviorType, String goodsId,
                                 Long activityId, String teamId, String source, String channel) {
        try {
            if (StringUtils.isBlank(userId)) return;
            SpuEntity owner = resolveOwner(goodsId, teamId);
            UserBehaviorMessage message = UserBehaviorMessage.builder()
                    .messageId(StringUtils.isBlank(eventKey)
                            ? SnowflakeIdGenerator.getInstance().nextIdStr()
                            : eventKey)
                    .userId(userId)
                    .behaviorType(behaviorType)
                    .goodsId(goodsId)
                    .spuId(owner == null ? null : owner.getSpuId())
                    .categoryId(owner == null ? null : owner.getCategoryId())
                    .merchantId(owner == null ? null : owner.getMerchantId())
                    .shopId(owner == null ? null : owner.getShopId())
                    .activityId(activityId)
                    .teamId(teamId)
                    .source(source)
                    .channel(channel)
                    .dataType("REAL")
                    .occurTime(new Date())
                    .build();
            // key 用 userId：同一用户行为进同一分区保证有序
            kafkaTemplate.send(UserBehaviorKafkaConstants.TOPIC, userId, JSON.toJSONString(message));
        } catch (Exception e) {
            // 埋点失败静默降级，不抛出
            log.warn("用户行为埋点发送失败 userId:{} behaviorType:{}", userId, behaviorType, e);
        }
    }

    private SpuEntity resolveOwner(String goodsId, String teamId) {
        try {
            String resolvedGoodsId = goodsId;
            if (StringUtils.isBlank(resolvedGoodsId) && StringUtils.isNotBlank(teamId)) {
                List<TeamMemberOrderEntity> members = tradeRepository.queryTeamMemberOrders(teamId);
                if (members != null && !members.isEmpty()) {
                    resolvedGoodsId = members.get(0).getGoodsId();
                }
            }
            return StringUtils.isBlank(resolvedGoodsId)
                    ? null
                    : goodsRepository.querySpuBySkuCode(resolvedGoodsId);
        } catch (Exception e) {
            // 归属补全失败时仍发布全平台事件，不能影响主业务。
            log.warn("用户行为归属解析失败 goodsId:{} teamId:{}", goodsId, teamId, e);
            return null;
        }
    }

}
