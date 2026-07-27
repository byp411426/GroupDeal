package cn.byp.trigger.listener;

import cn.byp.domain.trade.adapter.port.IRefundOrderPort;
import cn.byp.infrastructure.redis.IRedisService;
import cn.byp.trigger.service.IRefundOrderApplicationService;
import cn.byp.types.mq.RefundResultMqConstants;
import cn.byp.types.mq.RefundStockRollbackMessage;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RLock;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class RefundStockReverseMessageListener {

    private static final int MAX_RETRY_COUNT = 3;

    @Resource
    private IRefundOrderApplicationService refundOrderApplicationService;
    @Resource
    private IRefundOrderPort refundOrderPort;
    @Resource
    private IRedisService redisService;

    @RabbitListener(queues = RefundResultMqConstants.STOCK_ROLLBACK_QUEUE)
    public void onMessage(String messageBody) {
        RefundStockRollbackMessage message = JSON.parseObject(messageBody, RefundStockRollbackMessage.class);
        if (null == message || StringUtils.isBlank(message.getOrderId()) || StringUtils.isBlank(message.getUserId())) {
            return;
        }

        String lockKey = "refund:stock:lock:" + message.getOrderId();
        String idempotentKey = "refund:stock:done:" + message.getCommandId();
        String retryKey = "refund:stock:retry:" + message.getCommandId();
        RLock lock = redisService.getLock(lockKey);
        boolean lockAcquired = false;
        try {
            lockAcquired = lock.tryLock(2, 10, TimeUnit.SECONDS);
            if (!lockAcquired) {
                retry(message, retryKey, "stock reverse lock not acquired");
                return;
            }

            Boolean firstProcess = redisService.setNx(idempotentKey, 7, TimeUnit.DAYS);
            if (Boolean.FALSE.equals(firstProcess)) {
                return;
            }

            refundOrderApplicationService.handleStockReverse(message);
            redisService.remove(retryKey);
        } catch (Exception e) {
            redisService.remove(idempotentKey);
            retry(message, retryKey, e.getMessage());
            log.error("库存回补消费失败 orderId:{}", message.getOrderId(), e);
        } finally {
            if (lockAcquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void retry(RefundStockRollbackMessage message, String retryKey, String errorInfo) {
        long retryCount = redisService.incr(retryKey);
        if (retryCount > MAX_RETRY_COUNT) {
            log.error("库存回补消费失败，达到重试上限 orderId:{} error:{}", message.getOrderId(), errorInfo);
            return;
        }

        RefundStockRollbackMessage retryMessage = RefundStockRollbackMessage.builder()
                .messageId(message.getMessageId())
                .commandId(message.getCommandId())
                .orderId(message.getOrderId())
                .userId(message.getUserId())
                .activityId(message.getActivityId())
                .teamId(message.getTeamId())
                .goodsId(message.getGoodsId())
                .eventTime(new Date())
                .reason(message.getReason())
                .build();
        refundOrderPort.sendStockRollbackMessage(retryMessage);
    }
}
