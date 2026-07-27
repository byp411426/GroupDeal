package cn.byp.domain.dashboard.service;

import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.types.mq.UserBehaviorMessage;

/**
 * 看板服务接口
 */
public interface IDashboardService {

    /** 记录一次用户行为（由 Kafka 消费者调用） */
    void recordBehavior(String userId, String behaviorCode);

    /** 按消息发生时间聚合平台、商家和店铺口径，并对 Kafka 重投幂等。 */
    void recordBehavior(UserBehaviorMessage message);

    /** 查询指定日期实时看板数据，statDate 格式 yyyyMMdd，null 表示今天 */
    DashboardDataEntity queryRealtimeData(String statDate);

    /** 查询指定统计作用域；scope 为空表示全平台。 */
    DashboardDataEntity queryRealtimeData(String statDate, String scope);

}
