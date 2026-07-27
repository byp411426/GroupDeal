package cn.byp.domain.trade.service.refund.factory;

import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.domain.trade.service.refund.IRefundOrderStrategy;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class RefundOrderStrategyFactory {

    private final Map<RefundSceneEnumVO, IRefundOrderStrategy> strategyMap = new EnumMap<>(RefundSceneEnumVO.class);

    public RefundOrderStrategyFactory(List<IRefundOrderStrategy> strategyList) {
        for (IRefundOrderStrategy strategy : strategyList) {
            strategyMap.put(strategy.refundScene(), strategy);
        }
    }

    public IRefundOrderStrategy getStrategy(RefundSceneEnumVO refundSceneEnumVO) {
        return strategyMap.get(refundSceneEnumVO);
    }
}
