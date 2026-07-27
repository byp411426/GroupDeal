package cn.byp.types.mq;

public final class RefundResultMqConstants {

    private RefundResultMqConstants() {
    }

    public static final String EXCHANGE = "groupdeal.refund.result.exchange";
    public static final String QUEUE = "groupdeal.refund.result.queue";
    public static final String ROUTING_KEY = "groupdeal.refund.result";

    public static final String STOCK_ROLLBACK_EXCHANGE = "groupdeal.refund.stock.exchange";
    public static final String STOCK_ROLLBACK_QUEUE = "groupdeal.refund.stock.rollback.queue";
    public static final String STOCK_ROLLBACK_ROUTING_KEY = "groupdeal.refund.stock.rollback";
}
