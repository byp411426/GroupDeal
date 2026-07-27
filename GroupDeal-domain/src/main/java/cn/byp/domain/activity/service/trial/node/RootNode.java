package cn.byp.domain.activity.service.trial.node;

import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.activity.service.trial.AbstractGroupBuyMarketSupport;
import cn.byp.domain.activity.service.trial.factory.DefaultActivityStrategyFactory;
import cn.byp.types.design.framework.tree.AbstractStrategyRouter;
import cn.byp.types.design.framework.tree.StrategyHandler;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import io.micrometer.common.util.StringUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Service
@Slf4j
public class RootNode extends AbstractGroupBuyMarketSupport<MarketProductEntity, DefaultActivityStrategyFactory.DynamicContext, TrialBalanceEntity> {

    @Resource
    private SwitchRoot switchRoot;


    @Override
    protected TrialBalanceEntity doApply(MarketProductEntity requestParameter, DefaultActivityStrategyFactory.DynamicContext dynamicContext) throws Exception {


        if (StringUtils.isBlank(requestParameter.getUserId()) ||
                StringUtils.isBlank(requestParameter.getGoodsId()) ||
                StringUtils.isBlank(requestParameter.getSource()) ||
                StringUtils.isBlank(requestParameter.getChannel())

        ){
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),ResponseCode.ILLEGAL_PARAMETER.getInfo());
        }
        //        执行完以后，流转走
        return router(requestParameter, dynamicContext);
    }

    @Override
    //实现完这个逻辑往哪走，路由到哪
    public StrategyHandler<MarketProductEntity, DefaultActivityStrategyFactory.DynamicContext, TrialBalanceEntity> get(MarketProductEntity requestment, DefaultActivityStrategyFactory.DynamicContext dynamicContext) {
        return switchRoot;
    }
}
