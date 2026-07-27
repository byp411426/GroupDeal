package cn.byp.trigger.listener;

import cn.byp.domain.social.model.valobj.NotificationTypeEnumVO;
import cn.byp.domain.social.service.ISocialService;
import cn.byp.domain.trade.model.entity.TradePaySuccessEntity;
import cn.byp.domain.trade.model.entity.TradePaySettlementEntity;
import cn.byp.domain.trade.service.ITradeSettlementOrderService;
import cn.byp.trigger.kafka.UserBehaviorEventPublisher;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import cn.byp.types.mq.PaySuccessMessage;
import cn.byp.types.mq.PaySuccessMqConstants;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PaySuccessMessageListener {

    @Resource
    private ITradeSettlementOrderService tradeSettlementOrderService;

    @Resource
    private ISocialService socialService;

    @Resource
    private UserBehaviorEventPublisher userBehaviorEventPublisher;

    @RabbitListener(queues = PaySuccessMqConstants.QUEUE)
    public void onMessage(String messageBody) throws Exception {
        PaySuccessMessage paySuccessMessage = JSON.parseObject(messageBody, PaySuccessMessage.class);
        log.info("接收商城支付成功MQ {}", messageBody);

        TradePaySettlementEntity settlement = tradeSettlementOrderService.settlementMarketPayOrder(TradePaySuccessEntity.builder()
                .source(paySuccessMessage.getSource())
                .channel(paySuccessMessage.getChannel())
                .userId(paySuccessMessage.getUserId())
                .outTradeNo(paySuccessMessage.getOutTradeNo())
                .outTradeTime(paySuccessMessage.getOutTradeTime())
                .build());

        try {
            socialService.sendNotification(
                    paySuccessMessage.getUserId(),
                    "支付成功",
                    "订单 " + paySuccessMessage.getOutTradeNo() + " 已支付成功，正在等待拼团结果。",
                    NotificationTypeEnumVO.PAYMENT_SUCCESS.getCode(),
                    paySuccessMessage.getOutTradeNo());
        } catch (Exception e) {
            log.warn("支付成功站内通知发送失败 userId:{} outTradeNo:{}",
                    paySuccessMessage.getUserId(), settlement.getOutTradeNo(), e);
        }

        userBehaviorEventPublisher.publishIdempotent(
                "SETTLEMENT:" + paySuccessMessage.getOutTradeNo(),
                paySuccessMessage.getUserId(),
                UserBehaviorTypeEnum.SETTLEMENT.getCode(),
                paySuccessMessage.getGoodsId(),
                paySuccessMessage.getActivityId(),
                settlement.getTeamId(),
                paySuccessMessage.getSource(),
                paySuccessMessage.getChannel());
    }

}
