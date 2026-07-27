package cn.byp.domain.trade.service.delivery;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.DeliveryTaskEntity;
import cn.byp.domain.trade.service.ITradeDeliveryService;
import cn.byp.domain.social.model.valobj.NotificationTypeEnumVO;
import cn.byp.domain.social.service.ISocialService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class TradeDeliveryService implements ITradeDeliveryService {

    @Resource
    private ITradeRepository repository;

    @Resource
    private ISocialService socialService;

    @Override
    public Map<String, Integer> execDeliveryJob() throws Exception {
        log.info("拼团交易-执行模拟发货任务");

        List<DeliveryTaskEntity> deliveryTaskEntityList = repository.queryUnExecutedDeliveryTaskList();
        int successCount = 0;
        for (DeliveryTaskEntity deliveryTaskEntity : deliveryTaskEntityList) {
            boolean delivered = repository.markDeliveryCompleted(deliveryTaskEntity.getUserId(), deliveryTaskEntity.getOutTradeNo(), "模拟发货成功");
            if (delivered) {
                repository.updateDeliveryTaskStatusSuccess(deliveryTaskEntity.getOutTradeNo(), "模拟发货成功");
                try {
                    socialService.sendNotification(
                            deliveryTaskEntity.getUserId(),
                            "订单已发货",
                            "订单 " + deliveryTaskEntity.getOutTradeNo() + " 已发货，请留意后续物流状态。",
                            NotificationTypeEnumVO.DELIVERY_SUCCESS.getCode(),
                            deliveryTaskEntity.getOutTradeNo());
                } catch (Exception e) {
                    log.warn("发货站内通知发送失败 userId:{} outTradeNo:{}",
                            deliveryTaskEntity.getUserId(), deliveryTaskEntity.getOutTradeNo(), e);
                }
                successCount += 1;
            }
        }

        Map<String, Integer> resultMap = new HashMap<>();
        resultMap.put("waitCount", deliveryTaskEntityList.size());
        resultMap.put("successCount", successCount);
        return resultMap;
    }

}
