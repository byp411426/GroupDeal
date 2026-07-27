package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.risk.adapter.repository.IRiskControlRepository;
import cn.byp.domain.risk.model.entity.RiskControlLogEntity;
import cn.byp.infrastructure.dao.IRiskControlDao;
import cn.byp.infrastructure.dao.po.RiskControlLog;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 风控仓库实现
 */
@Slf4j
@Repository
public class RiskControlRepository implements IRiskControlRepository {

    private static final String BLACKLIST_USER_KEY = "groupdeal:blacklist:user:";
    private static final String BLACKLIST_IP_KEY = "groupdeal:blacklist:ip:";
    private static final String BLACKLIST_DEVICE_KEY = "groupdeal:blacklist:device:";
    private static final String FREQUENCY_KEY_PREFIX = "groupdeal:freq:";

    @Resource
    private IRiskControlDao riskControlDao;
    @Resource
    private IRedisService redisService;

    @Override
    public boolean saveRiskLog(RiskControlLogEntity entity) {
        RiskControlLog log = RiskControlLog.builder()
                .logId(entity.getLogId())
                .userId(entity.getUserId())
                .action(entity.getAction())
                .clientIp(entity.getClientIp())
                .deviceId(entity.getDeviceId())
                .riskType(entity.getRiskType())
                .riskLevel(entity.getRiskLevel())
                .riskDesc(entity.getRiskDesc())
                .build();
        return riskControlDao.insert(log) > 0;
    }

    @Override
    public List<RiskControlLogEntity> queryRiskLogs(String userId, int limit) {
        List<RiskControlLog> logs = riskControlDao.queryByUserId(userId, limit);
        if (null == logs || logs.isEmpty()) {
            return Collections.emptyList();
        }
        return logs.stream().map(l -> RiskControlLogEntity.builder()
                .logId(l.getLogId())
                .userId(l.getUserId())
                .action(l.getAction())
                .clientIp(l.getClientIp())
                .deviceId(l.getDeviceId())
                .riskType(l.getRiskType())
                .riskLevel(l.getRiskLevel())
                .riskDesc(l.getRiskDesc())
                .createTime(l.getCreateTime())
                .build()).collect(Collectors.toList());
    }

    @Override
    public boolean isBlacklisted(String userId) {
        return redisService.isExists(BLACKLIST_USER_KEY + userId);
    }

    @Override
    public boolean isIpBlacklisted(String ip) {
        return redisService.isExists(BLACKLIST_IP_KEY + ip);
    }

    @Override
    public boolean isDeviceBlacklisted(String deviceId) {
        return redisService.isExists(BLACKLIST_DEVICE_KEY + deviceId);
    }

    @Override
    public boolean tryAcquireToken(String userId, String action, long expireMillis) {
        String key = FREQUENCY_KEY_PREFIX + userId + ":" + action;
        return redisService.setNx(key, expireMillis, TimeUnit.MILLISECONDS);
    }

}
