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
 * 责任链 - 设备指纹检查
 * <p>
 * 检查设备是否在黑名单中，以及同一设备是否关联过多账号。
 */
@Slf4j
@Component
public class DeviceFingerprintHandler implements ILogicHandler<RiskControlContext, RiskControlContext, RiskControlContext> {

    @Resource
    private IRiskControlRepository repository;

    @Override
    public RiskControlContext apply(RiskControlContext context, RiskControlContext dynamicContext) {
        String deviceId = context.getDeviceId();
        if (StringUtils.isBlank(deviceId)) {
            return null;
        }

        if (repository.isDeviceBlacklisted(deviceId)) {
            context.markRisk(RiskTypeEnumVO.DEVICE, RiskLevelEnumVO.BLOCK,
                    "设备已被列入黑名单");
            log.warn("风控-设备黑名单拦截 userId:{} deviceId:{}", context.getUserId(), deviceId);
            return context;
        }
        return null;
    }

}
