package cn.byp.types.mq;

public final class RefundMqConstants {

    private RefundMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.refund.exchange";

    public static final String PAY_REFUND_REQUEST_QUEUE = "groupdeal.refund.pay.request.queue";
    public static final String PAY_REFUND_REQUEST_ROUTING_KEY = "groupdeal.refund.pay.request";

    public static final String PAY_REFUND_RESULT_QUEUE = "groupdeal.refund.pay.result.queue";
    public static final String PAY_REFUND_RESULT_ROUTING_KEY = "groupdeal.refund.pay.result";

    public static final String STOCK_REVERSE_QUEUE = "groupdeal.refund.stock.reverse.queue";
    public static final String STOCK_REVERSE_ROUTING_KEY = "groupdeal.refund.stock.reverse";
}
