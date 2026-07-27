package cn.byp.domain.risk.service;

import cn.byp.domain.risk.adapter.repository.IRiskControlRepository;
import cn.byp.domain.risk.model.entity.RiskControlContext;
import cn.byp.domain.risk.model.entity.RiskControlLogEntity;
import cn.byp.domain.risk.model.valobj.RiskLevelEnumVO;
import cn.byp.domain.risk.service.handler.*;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.design.framework.link.model2.LinkArmory;
import cn.byp.types.design.framework.link.model2.chain.BusinessLinkedList;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 风控服务实现
 * <p>
 * 使用 {@link BusinessLinkedList} 责任链模式编排风控检查节点：
 * <ol>
 *   <li>{@link FrequencyCheckHandler} - 频率检查</li>
 *   <li>{@link DeviceFingerprintHandler} - 设备指纹检查</li>
 *   <li>{@link UserBehaviorHandler} - 用户行为检查</li>
 *   <li>{@link BlacklistHandler} - 黑名单检查</li>
 * </ol>
 * 任一节点命中即返回，后续节点不再执行。
 */
@Slf4j
@Service
public class RiskControlService implements IRiskControlService {

    @Resource
    private IRiskControlRepository repository;

    @Resource
    private FrequencyCheckHandler frequencyCheckHandler;
    @Resource
    private DeviceFingerprintHandler deviceFingerprintHandler;
    @Resource
    private UserBehaviorHandler userBehaviorHandler;
    @Resource
    private BlacklistHandler blacklistHandler;

    private BusinessLinkedList<RiskControlContext, RiskControlContext, RiskControlContext> riskChain;

    @PostConstruct
    public void init() {
        LinkArmory<RiskControlContext, RiskControlContext, RiskControlContext> armory =
                new LinkArmory<>("riskControlChain",
                        frequencyCheckHandler,
                        deviceFingerprintHandler,
                        userBehaviorHandler,
                        blacklistHandler);
        this.riskChain = armory.getLogicLink();
    }

    @Override
    public RiskControlContext check(RiskControlContext context) {
        if (null == context) {
            return null;
        }

        try {
            RiskControlContext result = riskChain.apply(context, context);

            // 如果责任链返回了非 null（命中风控），记录日志
            if (null != result && result.isBlocked()) {
                logRiskResult(result);
            } else {
                // 全部通过，设置 PASS
                context.setRiskLevel(RiskLevelEnumVO.PASS);
            }

            return null != result ? result : context;
        } catch (Exception e) {
            log.error("风控检查异常 userId:{} action:{}", context.getUserId(), context.getAction(), e);
            // 异常情况默认通过，避免影响正常业务
            context.setRiskLevel(RiskLevelEnumVO.PASS);
            return context;
        }
    }

    @Override
    public List<RiskControlLogEntity> queryRiskLogs(String userId, int limit) {
        return repository.queryRiskLogs(userId, Math.min(limit, 100));
    }

    private void logRiskResult(RiskControlContext context) {
        try {
            RiskControlLogEntity logEntity = RiskControlLogEntity.builder()
                    .logId(SnowflakeIdGenerator.getInstance().nextIdStr())
                    .userId(context.getUserId())
                    .action(context.getAction())
                    .clientIp(context.getClientIp())
                    .deviceId(context.getDeviceId())
                    .riskType(null != context.getRiskType() ? context.getRiskType().getCode() : null)
                    .riskLevel(null != context.getRiskLevel() ? context.getRiskLevel().getCode() : null)
                    .riskDesc(context.getRiskDesc())
                    .build();
            repository.saveRiskLog(logEntity);
        } catch (Exception e) {
            log.error("保存风控日志失败", e);
        }
    }

}
