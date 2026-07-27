package cn.byp.domain.risk.service.handler;

import cn.byp.domain.risk.adapter.repository.IRiskControlRepository;
import cn.byp.domain.risk.model.entity.RiskControlContext;
import cn.byp.domain.risk.model.valobj.RiskLevelEnumVO;
import cn.byp.domain.risk.model.valobj.RiskTypeEnumVO;
import cn.byp.types.design.framework.link.model2.handler.ILogicHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 责任链 - 用户行为检查
 * <p>
 * 检查用户IP是否在黑名单中。
 */
@Slf4j
@Component
public class UserBehaviorHandler implements ILogicHandler<RiskControlContext, RiskControlContext, RiskControlContext> {

    @Resource
    private IRiskControlRepository repository;

    @Override
    public RiskControlContext apply(RiskControlContext context, RiskControlContext dynamicContext) {
        String clientIp = context.getClientIp();
        if (StringUtils.isNotBlank(clientIp) && repository.isIpBlacklisted(clientIp)) {
            context.markRisk(RiskTypeEnumVO.BEHAVIOR, RiskLevelEnumVO.BLOCK,
                    "IP地址异常");
            log.warn("风控-IP黑名单拦截 userId:{} ip:{}", context.getUserId(), clientIp);
            return context;
        }
        return null;
    }

}
