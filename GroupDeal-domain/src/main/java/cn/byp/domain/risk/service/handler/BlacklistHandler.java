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
 * 责任链 - 用户黑名单检查
 * <p>
 * 检查用户是否在全局黑名单中。
 */
@Slf4j
@Component
public class BlacklistHandler implements ILogicHandler<RiskControlContext, RiskControlContext, RiskControlContext> {

    @Resource
    private IRiskControlRepository repository;

    @Override
    public RiskControlContext apply(RiskControlContext context, RiskControlContext dynamicContext) {
        String userId = context.getUserId();
        if (null == userId) {
            return null;
        }

        if (repository.isBlacklisted(userId)) {
            context.markRisk(RiskTypeEnumVO.BLACKLIST, RiskLevelEnumVO.BLOCK,
                    "用户已被列入黑名单");
            log.warn("风控-用户黑名单拦截 userId:{}", userId);
            return context;
        }
        return null;
    }

}
