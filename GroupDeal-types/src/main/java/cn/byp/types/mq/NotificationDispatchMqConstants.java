package cn.byp.types.mq;

/**
 * 通知分发 MQ 常量
 * <p>
 * 使用 Fanout 交换机，一条消息广播到所有绑定的队列。
 */
public final class NotificationDispatchMqConstants {

    private NotificationDispatchMqConstants() {
    }

    /** Fanout 交换机 */
    public static final String EXCHANGE = "groupdeal.notification.fanout.exchange";
    /** 站内通知队列 */
    public static final String IN_APP_QUEUE = "groupdeal.notification.inapp.queue";
    /** 短信通知队列 */
    public static final String SMS_QUEUE = "groupdeal.notification.sms.queue";
    /** 邮件通知队列 */
    public static final String EMAIL_QUEUE = "groupdeal.notification.email.queue";

}
