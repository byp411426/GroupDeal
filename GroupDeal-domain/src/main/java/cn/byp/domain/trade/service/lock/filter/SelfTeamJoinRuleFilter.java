package cn.byp.domain.trade.service.lock.filter;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.TradeLockRuleCommandEntity;
import cn.byp.domain.trade.model.entity.TradeLockRuleFilterBackEntity;
import cn.byp.domain.trade.service.lock.factory.TradeRuleFilterFactory;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SelfTeamJoinRuleFilter implements ILogicHandler<TradeLockRuleCommandEntity, TradeRuleFilterFactory.DynamicContext, TradeLockRuleFilterBackEntity> {

    @Resource
    private ITradeRepository repository;

    @Override
    public TradeLockRuleFilterBackEntity apply(TradeLockRuleCommandEntity requestParameter, TradeRuleFilterFactory.DynamicContext dynamicContext) throws Exception {
        if (StringUtils.isBlank(requestParameter.getTeamId())) {
            return next(requestParameter, dynamicContext);
        }

        Integer joinCount = repository.queryUserJoinTeamCount(requestParameter.getTeamId(), requestParameter.getUserId());
        if (null != joinCount && joinCount > 0) {
            log.info("交易规则过滤-禁止重复加入同一拼团 userId:{} teamId:{}", requestParameter.getUserId(), requestParameter.getTeamId());
            throw new AppException(ResponseCode.E0107);
        }

        return next(requestParameter, dynamicContext);
    }
}
