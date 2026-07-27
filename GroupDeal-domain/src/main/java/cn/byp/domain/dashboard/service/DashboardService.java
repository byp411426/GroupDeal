package cn.byp.domain.dashboard.service;

import cn.byp.domain.dashboard.adapter.repository.IDashboardRepository;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import cn.byp.types.mq.UserBehaviorMessage;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 运营行为看板服务（独立域，非社交）
 * <p>
 * 统计 VIEW/LOCK/SETTLEMENT 等行为 PV·UV 与转化，服务运营分析。
 * 不并入 social；边界说明见 docs/course/Domain_Boundary.md。
 */
@Slf4j
@Service
public class DashboardService implements IDashboardService {

    @Resource
    private IDashboardRepository repository;

    @Override
    public void recordBehavior(String userId, String behaviorCode) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(behaviorCode)) return;
        String statDate = new SimpleDateFormat("yyyyMMdd").format(new Date());
        repository.incrBehaviorPv(statDate, behaviorCode);
        repository.recordBehaviorUv(statDate, behaviorCode, userId);
    }

    @Override
    public void recordBehavior(UserBehaviorMessage message) {
        if (message == null
                || StringUtils.isBlank(message.getUserId())
                || StringUtils.isBlank(message.getBehaviorType())
                || !"REAL".equalsIgnoreCase(message.getDataType())) {
            return;
        }
        Date occurTime = message.getOccurTime() == null ? new Date() : message.getOccurTime();
        String statDate = new SimpleDateFormat("yyyyMMdd").format(occurTime);
        if (!repository.markMessageProcessed(statDate, message.getMessageId())) {
            log.debug("忽略重复看板消息 messageId:{}", message.getMessageId());
            return;
        }

        // 全平台口径沿用历史 Key。
        repository.incrBehaviorPv(statDate, message.getBehaviorType());
        repository.recordBehaviorUv(statDate, message.getBehaviorType(), message.getUserId());

        if (message.getMerchantId() != null) {
            recordScoped(statDate, message, "merchant:" + message.getMerchantId());
        }
        if (message.getShopId() != null) {
            recordScoped(statDate, message, "shop:" + message.getShopId());
        }
        if (message.getCategoryId() != null) {
            recordScoped(statDate, message, "category:" + message.getCategoryId());
        }
        if (message.getSpuId() != null) {
            recordScoped(statDate, message, "spu:" + message.getSpuId());
        }
        if (StringUtils.isNotBlank(message.getGoodsId())) {
            recordScoped(statDate, message, "sku:" + message.getGoodsId());
        }
    }

    private void recordScoped(String statDate, UserBehaviorMessage message, String scope) {
        repository.incrBehaviorPv(statDate, message.getBehaviorType(), scope);
        repository.recordBehaviorUv(statDate, message.getBehaviorType(), message.getUserId(), scope);
    }

    @Override
    public DashboardDataEntity queryRealtimeData(String statDate) {
        return buildDashboard(statDate, null);
    }

    @Override
    public DashboardDataEntity queryRealtimeData(String statDate, String scope) {
        return buildDashboard(statDate, scope);
    }

    private DashboardDataEntity buildDashboard(String statDate, String scope) {
        if (StringUtils.isBlank(statDate)) {
            statDate = new SimpleDateFormat("yyyyMMdd").format(new Date());
        }
        long viewPv = queryPv(statDate, UserBehaviorTypeEnum.VIEW.getCode(), scope);
        long lockPv = queryPv(statDate, UserBehaviorTypeEnum.LOCK.getCode(), scope);
        long settlementPv = queryPv(statDate, UserBehaviorTypeEnum.SETTLEMENT.getCode(), scope);
        long assistPv = queryPv(statDate, UserBehaviorTypeEnum.ASSIST.getCode(), scope);

        return DashboardDataEntity.builder()
                .statDate(statDate)
                .scopeType(scopeType(scope))
                .scopeId(scopeId(scope))
                .viewPv(viewPv)
                .viewUv(queryUv(statDate, UserBehaviorTypeEnum.VIEW.getCode(), scope))
                .lockPv(lockPv)
                .lockUv(queryUv(statDate, UserBehaviorTypeEnum.LOCK.getCode(), scope))
                .settlementPv(settlementPv)
                .settlementUv(queryUv(statDate, UserBehaviorTypeEnum.SETTLEMENT.getCode(), scope))
                .assistPv(assistPv)
                .assistUv(queryUv(statDate, UserBehaviorTypeEnum.ASSIST.getCode(), scope))
                .lockConversionRate(rate(lockPv, viewPv))
                .settlementConversionRate(rate(settlementPv, lockPv))
                .build();
    }

    private long queryPv(String statDate, String code, String scope) {
        return StringUtils.isBlank(scope)
                ? repository.queryBehaviorPv(statDate, code)
                : repository.queryBehaviorPv(statDate, code, scope);
    }

    private long queryUv(String statDate, String code, String scope) {
        return StringUtils.isBlank(scope)
                ? repository.queryBehaviorUv(statDate, code)
                : repository.queryBehaviorUv(statDate, code, scope);
    }

    private String scopeType(String scope) {
        if (StringUtils.isBlank(scope)) return "PLATFORM";
        if (scope.startsWith("shop:")) return "SHOP";
        if (scope.startsWith("category:")) return "CATEGORY";
        if (scope.startsWith("spu:")) return "SPU";
        if (scope.startsWith("sku:")) return "SKU";
        return "MERCHANT";
    }

    private Long scopeId(String scope) {
        if (StringUtils.isBlank(scope) || !scope.contains(":")) return null;
        try {
            return Long.valueOf(scope.substring(scope.indexOf(':') + 1));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private double rate(long numerator, long denominator) {
        if (denominator <= 0) return 0.0;
        return Math.round(numerator * 10000.0 / denominator) / 100.0;
    }

}
