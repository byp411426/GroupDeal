package cn.byp.trigger.listener;

import cn.byp.infrastructure.redis.IRedisService;
import cn.byp.trigger.service.IRefundOrderApplicationService;
import cn.byp.types.mq.RefundResultMessage;
import cn.byp.types.mq.RefundResultMqConstants;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class RefundResultMessageListener {

    @Resource
    private IRefundOrderApplicationService refundOrderApplicationService;
    @Resource
    private IRedisService redisService;

    @RabbitListener(queues = RefundResultMqConstants.QUEUE)
    public void onMessage(String messageBody) throws Exception {
        RefundResultMessage refundResultMessage = JSON.parseObject(messageBody, RefundResultMessage.class);
        if (null == refundResultMessage) {
            return;
        }

        String lockKey = "groupdeal:refund:result:lock:" + refundResultMessage.getOrderId();
        String idempotentKey = "groupdeal:refund:result:idempotent:" + refundResultMessage.getMessageId();
        String retryKey = "groupdeal:refund:result:retry:" + refundResultMessage.getMessageId();

        RLock lock = redisService.getLock(lockKey);
        boolean locked = false;
        try {
            locked = lock.tryLock(3, 10, TimeUnit.SECONDS);
            if (!locked) {
                throw new IllegalStateException("refund result lock busy");
            }

            Boolean firstConsume = redisService.setNx(idempotentKey, 1, TimeUnit.DAYS);
            if (Boolean.FALSE.equals(firstConsume)) {
                log.info("退款结果消息已处理，忽略重复消费 messageId:{}", refundResultMessage.getMessageId());
                return;
            }

            refundOrderApplicationService.handlePayRefundResult(refundResultMessage);
            redisService.remove(retryKey);
        } catch (Exception e) {
            Long retryCount = redisService.incr(retryKey);
            if (null != retryCount && retryCount > 3) {
                log.error("退款结果消息处理失败，达到重试上限 messageId:{} message:{}", refundResultMessage.getMessageId(), e.getMessage());
                redisService.remove(retryKey);
                return;
            }
            throw e;
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
