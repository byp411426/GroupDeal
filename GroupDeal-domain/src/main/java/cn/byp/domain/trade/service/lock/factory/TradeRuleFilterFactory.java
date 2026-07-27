package cn.byp.domain.trade.service.lock.factory;

import cn.byp.domain.trade.model.entity.GroupBuyActivityEntity;
import cn.byp.domain.trade.model.entity.TradeLockRuleCommandEntity;
import cn.byp.domain.trade.model.entity.TradeLockRuleFilterBackEntity;
import cn.byp.domain.trade.service.lock.filter.ActivityUsabilityRuleFilter;
import cn.byp.domain.trade.service.lock.filter.SelfTeamJoinRuleFilter;
import cn.byp.domain.trade.service.lock.filter.UserTakeLimitRuleFilter;
import cn.byp.types.design.framework.link.model2.LinkArmory;
import cn.byp.types.design.framework.link.model2.chain.BusinessLinkedList;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 交易规则过滤工厂
 * @create 2025-01-25 08:41
 */
@Slf4j
@Service
public class TradeRuleFilterFactory {

    @Bean("tradeRuleFilter")
    public BusinessLinkedList<TradeLockRuleCommandEntity, DynamicContext, TradeLockRuleFilterBackEntity> tradeRuleFilter(
            ActivityUsabilityRuleFilter activityUsabilityRuleFilter,
            SelfTeamJoinRuleFilter selfTeamJoinRuleFilter,
            UserTakeLimitRuleFilter userTakeLimitRuleFilter) {
        // 组装链
        LinkArmory<TradeLockRuleCommandEntity, DynamicContext, TradeLockRuleFilterBackEntity> linkArmory =
                new LinkArmory<>("交易规则过滤链", activityUsabilityRuleFilter, selfTeamJoinRuleFilter, userTakeLimitRuleFilter);

        // 链对象
        return linkArmory.getLogicLink();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DynamicContext {

        private GroupBuyActivityEntity groupBuyActivity;

    }

}
