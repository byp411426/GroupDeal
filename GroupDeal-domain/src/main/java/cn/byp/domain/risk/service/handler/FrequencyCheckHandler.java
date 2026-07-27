package cn.byp.domain.risk.service.handler;

import cn.byp.domain.risk.adapter.repository.IRiskControlRepository;
import cn.byp.domain.risk.model.entity.RiskControlContext;
import cn.byp.domain.risk.model.valobj.RiskLevelEnumVO;
import cn.byp.domain.risk.model.valobj.RiskTypeEnumVO;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 责任链 - 频率检查
 * <p>
 * 基于 Redis setNx 实现操作频率限制，防止短时间内重复请求。
 */
@Slf4j
@Component
public class FrequencyCheckHandler implements ILogicHandler<RiskControlContext, RiskControlContext, RiskControlContext> {

    /** 默认操作间隔（毫秒） */
    private static final long DEFAULT_INTERVAL_MILLIS = 3000;

    @Resource
    private IRiskControlRepository repository;

    @Override
    public RiskControlContext apply(RiskControlContext context, RiskControlContext dynamicContext) {
        String userId = context.getUserId();
        String action = context.getAction();
        if (null == userId || null == action) {
            return null;
        }

        boolean acquired = repository.tryAcquireToken(userId, action, DEFAULT_INTERVAL_MILLIS);
        if (!acquired) {
            context.markRisk(RiskTypeEnumVO.FREQUENCY, RiskLevelEnumVO.BLOCK,
                    "操作过于频繁，请稍后再试");
            log.warn("风控-频率拦截 userId:{} action:{}", userId, action);
            return context;
        }
        return null;
    }

}
