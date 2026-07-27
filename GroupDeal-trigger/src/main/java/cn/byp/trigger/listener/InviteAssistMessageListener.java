package cn.byp.trigger.listener;

import cn.byp.domain.invite.model.entity.InviteAssistContext;
import cn.byp.domain.invite.service.IInviteAssistService;
import cn.byp.trigger.kafka.UserBehaviorEventPublisher;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import cn.byp.types.mq.InviteAssistMessage;
import cn.byp.types.mq.InviteAssistMqConstants;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 邀请助力 MQ 消息监听器
 * <p>
 * 接收邀请助力消息，通过策略树根据被邀请人类型执行不同的助力奖励策略。
 */
@Slf4j
@Component
public class InviteAssistMessageListener {

    @Resource
    private IInviteAssistService inviteAssistService;

    @Resource
    private UserBehaviorEventPublisher userBehaviorEventPublisher;

    @RabbitListener(queues = InviteAssistMqConstants.QUEUE)
    public void onMessage(String messageBody) {
        try {
            InviteAssistMessage message = JSON.parseObject(messageBody, InviteAssistMessage.class);
            log.info("接收邀请助力MQ inviter:{} invitee:{} teamId:{}",
                    message.getInviterUserId(), message.getInviteeUserId(), message.getTeamId());

            InviteAssistContext context = InviteAssistContext.builder()
                    .inviterUserId(message.getInviterUserId())
                    .inviteeUserId(message.getInviteeUserId())
                    .teamId(message.getTeamId())
                    .activityId(message.getActivityId())
                    .build();

            String result = inviteAssistService.processAssist(context);
            log.info("邀请助力处理完成 inviter:{} invitee:{} result:{}",
                    message.getInviterUserId(), message.getInviteeUserId(), result);

            userBehaviorEventPublisher.publishIdempotent("ASSIST:" + message.getMessageId(),
                    message.getInviterUserId(),
                    UserBehaviorTypeEnum.ASSIST.getCode(), null,
                    message.getActivityId(), message.getTeamId(), null, null);
        } catch (Exception e) {
            log.error("邀请助力MQ处理失败 message:{}", messageBody, e);
        }
    }

}
