package cn.byp.domain.activity.service.trial.node;

import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.service.trial.AbstractGroupBuyMarketSupport;
import cn.byp.domain.activity.service.trial.factory.DefaultActivityStrategyFactory;
import cn.byp.types.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class TagNode extends AbstractGroupBuyMarketSupport<MarketProductEntity, DefaultActivityStrategyFactory.DynamicContext, TrialBalanceEntity> {

    @Resource
    private EndNode endNode;


    @Override
    protected TrialBalanceEntity doApply(MarketProductEntity requestParameter, DefaultActivityStrategyFactory.DynamicContext dynamicContext) throws Exception {


        //获取拼团活动配置
        GroupBuyActivityDiscountVO groupBuyActivityDiscountVO = dynamicContext.getGroupBuyActivityDiscountVO();
        String tagId = groupBuyActivityDiscountVO.getTagId();
        boolean visible = groupBuyActivityDiscountVO.isVisible();
        boolean enable = groupBuyActivityDiscountVO.isEnable();

        //人群标签配置为空说明压根不走Tag Node过滤，直接router走，如果不为空说明我只让是这个人群标签的人能看到
        if (StringUtils.isBlank(tagId)) {
            dynamicContext.setVisible(true);
            dynamicContext.setEnable(true);
            return router(requestParameter, dynamicContext);
        }
    //判断用户ID是否在人群范围内，visible和enable值为true则表示没有拼团配置限制，那么就直接
    //其实visible和enable表示是否有限制，有限制为false，无限制为true
    //只有不在人群标签内，还有可见限制的才不可见。换句话说就是在人群标签或者没有限制的都可见
        boolean tagCrowdRange = repository.isTagCrowdRange(tagId, requestParameter.getUserId());
        dynamicContext.setVisible(tagCrowdRange||visible);
        dynamicContext.setEnable(tagCrowdRange||enable);
        //路由走
        return router(requestParameter, dynamicContext);
    }







//设置路由到endNode
    @Override
    public StrategyHandler<MarketProductEntity, DefaultActivityStrategyFactory.DynamicContext, TrialBalanceEntity> get(MarketProductEntity requestParameter, DefaultActivityStrategyFactory.DynamicContext dynamicContext) {
        return endNode;
    }
}
