package cn.byp.infrastructure.adapter.port;

import cn.byp.domain.trade.adapter.port.IRefundOrderPort;
import cn.byp.types.mq.RefundCommandMessage;
import cn.byp.types.mq.RefundCommandMqConstants;
import cn.byp.types.mq.RefundResultMqConstants;
import cn.byp.types.mq.RefundStockRollbackMessage;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RefundOrderPort implements IRefundOrderPort {

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Override
    public void sendRefundCommand(RefundCommandMessage message) {
        rabbitTemplate.convertAndSend(
                RefundCommandMqConstants.EXCHANGE,
                RefundCommandMqConstants.ROUTING_KEY,
                JSON.toJSONString(message));
    }

    @Override
    public void sendStockRollbackMessage(RefundStockRollbackMessage message) {
        rabbitTemplate.convertAndSend(
                RefundResultMqConstants.STOCK_ROLLBACK_EXCHANGE,
                RefundResultMqConstants.STOCK_ROLLBACK_ROUTING_KEY,
                JSON.toJSONString(message));
    }
}
