package cn.byp.domain.trade.service.teamexpire.handler;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.TeamExpireContext;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 责任链 - 第一步：更新团状态为失败
 */
@Slf4j
@Component
public class TeamStatusUpdateHandler implements ILogicHandler<TeamExpireContext, TeamExpireContext, String> {

    @Resource
    private ITradeRepository tradeRepository;

    @Override
    public String apply(TeamExpireContext context, TeamExpireContext dynamicContext) {
        boolean updated = tradeRepository.markTeamAsFailed(context.getTeamId());
        context.setTeamStatusUpdated(updated);
        log.info("拼团到期-团状态更新 teamId:{} updated:{}", context.getTeamId(), updated);
        return null; // 继续下一步
    }

}
