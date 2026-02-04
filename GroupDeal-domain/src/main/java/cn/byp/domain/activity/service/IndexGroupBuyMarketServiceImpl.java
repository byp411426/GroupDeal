package cn.byp.domain.activity.service;

import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.activity.service.trial.factory.DefaultActivityStrategyFactory;
import cn.byp.types.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;


@Service
public class IndexGroupBuyMarketServiceImpl implements IIndexGroupBuyMarketService{
    @Resource
    private DefaultActivityStrategyFactory defaultActivityStrategyFactory;

    @Override
    public TrialBalanceEntity indexMarketTrial(MarketProductEntity marketProductEntity) throws Exception {
        //调用工厂方法，实际上就是隐式传递RootNode
        StrategyHandler<MarketProductEntity, DefaultActivityStrategyFactory.DynamicContext, TrialBalanceEntity> strategyHandler = defaultActivityStrategyFactory.strategyHandler();
        //调用一下执行方法
        TrialBalanceEntity trialBalanceEntity = strategyHandler.apply(marketProductEntity, new DefaultActivityStrategyFactory.DynamicContext());
        return trialBalanceEntity;
    }
}
