package cn.byp.types.mq;

/**
 * 用户行为埋点 Kafka 常量
 */
public final class UserBehaviorKafkaConstants {

    private UserBehaviorKafkaConstants() {
    }

    /** 用户行为日志 Topic */
    public static final String TOPIC = "groupdeal.user.behavior.log";
    /** 看板聚合消费组 */
    public static final String GROUP_DASHBOARD = "groupdeal-dashboard-group";

}
