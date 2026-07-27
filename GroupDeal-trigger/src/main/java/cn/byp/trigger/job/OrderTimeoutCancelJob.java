package cn.byp.trigger.job;

import cn.byp.trigger.service.IRefundOrderApplicationService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class OrderTimeoutCancelJob {

    @Resource
    private IRefundOrderApplicationService refundOrderApplicationService;

    @Scheduled(cron = "${group-buy.job.refund-timeout.cron:0 */1 * * * ?}")
    public void exec() {
        try {
            int refundCount = refundOrderApplicationService.autoRefundTimeoutNoPayOrders(200);
            if (refundCount > 0) {
                log.info("定时任务，自动退单超时未支付订单 successCount:{}", refundCount);
            }
        } catch (Exception e) {
            log.error("定时任务，自动退单超时未支付订单失败", e);
        }
    }
}
