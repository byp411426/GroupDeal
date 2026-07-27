package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.dashboard.adapter.repository.IDashboardRepository;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RMap;
import org.springframework.stereotype.Repository;

/**
 * 看板仓库实现 - Redis 聚合计数
 */
@Slf4j
@Repository
public class DashboardRepository implements IDashboardRepository {

    /** v2 与历史/测试计数物理隔离，避免旧 Demo 数据污染正式口径。 */
    private static final String KEY_PREFIX = "groupdeal:dashboard:v2:";

    @Resource
    private IRedisService redisService;

    private String metricPrefix(String statDate, String scope) {
        return StringUtils.isBlank(scope)
                ? KEY_PREFIX + statDate
                : KEY_PREFIX + scope + ":" + statDate;
    }

    private String pvKey(String statDate, String behaviorCode, String scope) {
        return metricPrefix(statDate, scope) + ":pv:" + behaviorCode.toLowerCase();
    }

    private String uvKey(String statDate, String behaviorCode, String scope) {
        return metricPrefix(statDate, scope) + ":uv:" + behaviorCode.toLowerCase();
    }

    @Override
    public void incrBehaviorPv(String statDate, String behaviorCode) {
        redisService.incr(pvKey(statDate, behaviorCode, null));
    }

    @Override
    public void recordBehaviorUv(String statDate, String behaviorCode, String userId) {
        redisService.addToSet(uvKey(statDate, behaviorCode, null), userId);
    }

    @Override
    public long queryBehaviorPv(String statDate, String behaviorCode) {
        Long value = redisService.getAtomicLong(pvKey(statDate, behaviorCode, null));
        return null == value ? 0L : value;
    }

    @Override
    public long queryBehaviorUv(String statDate, String behaviorCode) {
        return redisService.getSetSize(uvKey(statDate, behaviorCode, null));
    }

    @Override
    public void incrBehaviorPv(String statDate, String behaviorCode, String scope) {
        redisService.incr(pvKey(statDate, behaviorCode, scope));
    }

    @Override
    public void recordBehaviorUv(String statDate, String behaviorCode, String userId, String scope) {
        redisService.addToSet(uvKey(statDate, behaviorCode, scope), userId);
    }

    @Override
    public long queryBehaviorPv(String statDate, String behaviorCode, String scope) {
        Long value = redisService.getAtomicLong(pvKey(statDate, behaviorCode, scope));
        return null == value ? 0L : value;
    }

    @Override
    public long queryBehaviorUv(String statDate, String behaviorCode, String scope) {
        return redisService.getSetSize(uvKey(statDate, behaviorCode, scope));
    }

    @Override
    public boolean markMessageProcessed(String statDate, String messageId) {
        if (StringUtils.isBlank(messageId)) {
            return true;
        }
        RMap<String, String> processed = redisService.getMap(KEY_PREFIX + "processed:" + statDate);
        return processed.putIfAbsent(messageId, "1") == null;
    }

}
