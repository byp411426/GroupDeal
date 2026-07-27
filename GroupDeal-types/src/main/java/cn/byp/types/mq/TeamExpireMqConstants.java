package cn.byp.types.mq;

/**
 * 拼团到期 MQ 常量
 */
public final class TeamExpireMqConstants {

    private TeamExpireMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.team.expire.exchange";
    public static final String QUEUE = "groupdeal.team.expire.queue";
    public static final String ROUTING_KEY = "groupdeal.team.expire";

}
