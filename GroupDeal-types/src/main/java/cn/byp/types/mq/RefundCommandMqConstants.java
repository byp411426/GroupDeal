package cn.byp.types.mq;

public final class RefundCommandMqConstants {

    private RefundCommandMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.refund.command.exchange";
    public static final String QUEUE = "mall.refund.command.queue";
    public static final String ROUTING_KEY = "mall.refund.command";
}
