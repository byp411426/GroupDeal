package cn.byp.domain.risk.service;

import cn.byp.domain.risk.model.entity.RiskControlContext;
import cn.byp.domain.risk.model.entity.RiskControlLogEntity;

import java.util.List;

/**
 * 风控服务接口
 * <p>
 * 使用责任链模式编排多个风控检查节点。
 */
public interface IRiskControlService {

    /**
     * 执行风控检查
     *
     * @param context 风控上下文
     * @return 检查后的上下文（包含风控结果）
     */
    RiskControlContext check(RiskControlContext context);

    /**
     * 查询用户风控日志
     */
    List<RiskControlLogEntity> queryRiskLogs(String userId, int limit);

}
