package cn.byp.domain.risk.adapter.repository;

import cn.byp.domain.risk.model.entity.RiskControlLogEntity;

import java.util.List;

/**
 * 风控仓库接口
 */
public interface IRiskControlRepository {

    /** 保存风控日志 */
    boolean saveRiskLog(RiskControlLogEntity entity);

    /** 查询用户风控日志 */
    List<RiskControlLogEntity> queryRiskLogs(String userId, int limit);

    /** 检查用户是否在黑名单中 */
    boolean isBlacklisted(String userId);

    /** 检查IP是否在黑名单中 */
    boolean isIpBlacklisted(String ip);

    /** 检查设备是否在黑名单中 */
    boolean isDeviceBlacklisted(String deviceId);

    /** 频率检查：尝试获取操作令牌（Redis setNx 实现） */
    boolean tryAcquireToken(String userId, String action, long expireMillis);

}
