package cn.byp.types.mq;

public final class PaySuccessMqConstants {

    private PaySuccessMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.pay.exchange";
    public static final String QUEUE = "groupdeal.pay.success.queue";
    public static final String ROUTING_KEY = "groupdeal.pay.success";

}
