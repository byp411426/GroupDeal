package cn.byp.trigger.job;

import cn.byp.trigger.service.IRefundOrderApplicationService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RefundMessageRetryJob {

    @Resource
    private IRefundOrderApplicationService refundOrderApplicationService;

    @Scheduled(cron = "${group-buy.job.refund-message-retry.cron:0 */1 * * * ?}")
    public void exec() {
        try {
            int retryCount = refundOrderApplicationService.retryPendingRefundMessages(100);
            if (retryCount > 0) {
                log.info("定时任务，重试退款本地消息 successCount:{}", retryCount);
            }
        } catch (Exception e) {
            log.error("定时任务，重试退款本地消息失败", e);
        }
    }
}
