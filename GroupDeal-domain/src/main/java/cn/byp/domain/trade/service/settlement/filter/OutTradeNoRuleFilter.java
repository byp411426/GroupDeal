package cn.byp.domain.trade.service.settlement.filter;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.MarketPayOrderEntity;
import cn.byp.domain.trade.model.entity.TradeSettlementRuleCommandEntity;
import cn.byp.domain.trade.model.entity.TradeSettlementRuleFilterBackEntity;
import cn.byp.domain.trade.model.valobj.TradeOrderStatusEnumVO;
import cn.byp.domain.trade.service.settlement.factory.TradeSettlementRuleFilterFactory;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;


/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 外部交易单号过滤；外部交易单号是否为退单
 * @create 2025-01-29 09:37
 */
@Slf4j
@Service
public class OutTradeNoRuleFilter implements ILogicHandler<TradeSettlementRuleCommandEntity, TradeSettlementRuleFilterFactory.DynamicContext, TradeSettlementRuleFilterBackEntity> {

    private static final long PAY_TIMEOUT_MILLIS = 30L * 60L * 1000L;

    @Resource
    private ITradeRepository repository;

    @Override
    public TradeSettlementRuleFilterBackEntity apply(TradeSettlementRuleCommandEntity requestParameter, TradeSettlementRuleFilterFactory.DynamicContext dynamicContext) throws Exception {
        log.info("结算规则过滤-外部单号校验{} outTradeNo:{}", requestParameter.getUserId(), requestParameter.getOutTradeNo());

        // 查询拼团信息
        MarketPayOrderEntity marketPayOrderEntity = repository.queryMarketPayOrderEntityByOutTradeNo(requestParameter.getUserId(), requestParameter.getOutTradeNo());

        if (null == marketPayOrderEntity) {
            log.error("不存在的外部交易单号或用户已退单，不需要做支付订单结算:{} outTradeNo:{}", requestParameter.getUserId(), requestParameter.getOutTradeNo());
            throw new AppException(ResponseCode.E0104);
        }

        if (TradeOrderStatusEnumVO.CREATE == marketPayOrderEntity.getTradeOrderStatusEnumVO()
                && null != marketPayOrderEntity.getCreateTime()
                && null != requestParameter.getOutTradeTime()) {
            Date expireTime = new Date(marketPayOrderEntity.getCreateTime().getTime() + PAY_TIMEOUT_MILLIS);
            if (!requestParameter.getOutTradeTime().before(expireTime)) {
                repository.cancelOrder(requestParameter.getUserId(), requestParameter.getOutTradeNo());
                throw new AppException(ResponseCode.E0108);
            }
        }

        dynamicContext.setMarketPayOrderEntity(marketPayOrderEntity);

        return next(requestParameter, dynamicContext);
    }

}
