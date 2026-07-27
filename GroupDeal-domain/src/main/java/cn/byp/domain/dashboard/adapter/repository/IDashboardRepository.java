package cn.byp.domain.dashboard.adapter.repository;

/**
 * 看板域仓库接口
 */
public interface IDashboardRepository {

    /** 行为 PV +1 */
    void incrBehaviorPv(String statDate, String behaviorCode);

    /** 行为 UV 记录用户 */
    void recordBehaviorUv(String statDate, String behaviorCode, String userId);

    /** 查询行为 PV */
    long queryBehaviorPv(String statDate, String behaviorCode);

    /** 查询行为 UV */
    long queryBehaviorUv(String statDate, String behaviorCode);

    /** 作用域行为 PV +1；scope 例如 merchant:1 / shop:2001 */
    default void incrBehaviorPv(String statDate, String behaviorCode, String scope) {
        incrBehaviorPv(statDate, behaviorCode);
    }

    /** 作用域行为 UV 记录用户 */
    default void recordBehaviorUv(String statDate, String behaviorCode, String userId, String scope) {
        recordBehaviorUv(statDate, behaviorCode, userId);
    }

    /** 查询作用域行为 PV */
    default long queryBehaviorPv(String statDate, String behaviorCode, String scope) {
        return queryBehaviorPv(statDate, behaviorCode);
    }

    /** 查询作用域行为 UV */
    default long queryBehaviorUv(String statDate, String behaviorCode, String scope) {
        return queryBehaviorUv(statDate, behaviorCode);
    }

    /**
     * 原子登记已处理的 Kafka 消息。
     *
     * @return true 表示首次处理；false 表示重复消息
     */
    default boolean markMessageProcessed(String statDate, String messageId) {
        return true;
    }

}
