package cn.byp.trigger.job;

import cn.byp.domain.trade.service.ITeamExpireService;
import cn.byp.types.mq.TeamExpireMessage;
import cn.byp.types.mq.TeamExpireMqConstants;
import cn.byp.types.common.SnowflakeIdGenerator;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 拼团到期扫描定时任务
 * <p>
 * 定时扫描到期未成团的拼团，发送 MQ 消息异步处理退款。
 */
@Slf4j
@Service
public class TeamExpireJob {

    @Resource
    private ITeamExpireService teamExpireService;

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Scheduled(cron = "${group-buy.job.team-expire.cron:0 */5 * * * ?}")
    public void exec() {
        try {
            List<String> expiredTeamIds = teamExpireService.scanExpiredTeams(100);
            if (expiredTeamIds.isEmpty()) {
                return;
            }

            log.info("定时任务-扫描到期拼团 count:{}", expiredTeamIds.size());

            for (String teamId : expiredTeamIds) {
                TeamExpireMessage message = TeamExpireMessage.builder()
                        .messageId(SnowflakeIdGenerator.getInstance().nextIdStr())
                        .teamId(teamId)
                        .sendTime(new Date())
                        .build();

                rabbitTemplate.convertAndSend(
                        TeamExpireMqConstants.EXCHANGE,
                        TeamExpireMqConstants.ROUTING_KEY,
                        JSON.toJSONString(message));
            }

            log.info("定时任务-到期拼团MQ发送完成 count:{}", expiredTeamIds.size());
        } catch (Exception e) {
            log.error("定时任务-扫描到期拼团失败", e);
        }
    }

}
