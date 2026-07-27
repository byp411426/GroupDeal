package cn.byp.types.mq;

/**
 * 邀请助力 MQ 常量
 */
public final class InviteAssistMqConstants {

    private InviteAssistMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.invite.exchange";
    public static final String QUEUE = "groupdeal.invite.assist.queue";
    public static final String ROUTING_KEY = "groupdeal.invite.assist";

}
