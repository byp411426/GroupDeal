package cn.byp.trigger.listener;

import cn.byp.domain.trade.service.ITeamExpireService;
import cn.byp.types.mq.TeamExpireMessage;
import cn.byp.types.mq.TeamExpireMqConstants;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 拼团到期 MQ 消息监听器
 * <p>
 * 接收到期拼团消息，通过责任链执行退款流程。
 */
@Slf4j
@Component
public class TeamExpireMessageListener {

    @Resource
    private ITeamExpireService teamExpireService;

    @RabbitListener(queues = TeamExpireMqConstants.QUEUE)
    public void onMessage(String messageBody) {
        try {
            TeamExpireMessage message = JSON.parseObject(messageBody, TeamExpireMessage.class);
            log.info("接收拼团到期MQ teamId:{}", message.getTeamId());

            String result = teamExpireService.processExpiredTeam(message.getTeamId());
            log.info("拼团到期处理完成 teamId:{} result:{}", message.getTeamId(), result);
        } catch (Exception e) {
            log.error("拼团到期MQ处理失败 message:{}", messageBody, e);
        }
    }

}
