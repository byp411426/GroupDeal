package cn.byp.trigger.job;

import cn.byp.domain.trade.service.ITradeDeliveryService;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class GroupBuyDeliveryJob {

    @Resource
    private ITradeDeliveryService tradeDeliveryService;

    @Scheduled(cron = "${group-buy.job.delivery.cron:0 0/5 * * * ?}")
    public void exec() {
        try {
            Map<String, Integer> result = tradeDeliveryService.execDeliveryJob();
            log.info("定时任务，模拟发货任务 result:{}", JSON.toJSONString(result));
        } catch (Exception e) {
            log.error("定时任务，模拟发货任务失败", e);
        }
    }

}
