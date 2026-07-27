package cn.byp.config;

import cn.byp.types.mq.PaySuccessMqConstants;
import cn.byp.types.mq.RefundCommandMqConstants;
import cn.byp.types.mq.RefundResultMqConstants;
import cn.byp.types.mq.TeamExpireMqConstants;
import cn.byp.types.mq.NotificationDispatchMqConstants;
import cn.byp.types.mq.InviteAssistMqConstants;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMqConfig {

    @Bean
    public DirectExchange paySuccessExchange() {
        return new DirectExchange(PaySuccessMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue paySuccessQueue() {
        return new Queue(PaySuccessMqConstants.QUEUE, true);
    }

    @Bean
    public Binding paySuccessBinding(@Qualifier("paySuccessQueue") Queue paySuccessQueue,
                                     @Qualifier("paySuccessExchange") DirectExchange paySuccessExchange) {
        return BindingBuilder.bind(paySuccessQueue).to(paySuccessExchange).with(PaySuccessMqConstants.ROUTING_KEY);
    }

    @Bean
    public DirectExchange refundCommandExchange() {
        return new DirectExchange(RefundCommandMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue refundCommandQueue() {
        return new Queue(RefundCommandMqConstants.QUEUE, true);
    }

    @Bean
    public Binding refundCommandBinding(@Qualifier("refundCommandQueue") Queue refundCommandQueue,
                                        @Qualifier("refundCommandExchange") DirectExchange refundCommandExchange) {
        return BindingBuilder.bind(refundCommandQueue).to(refundCommandExchange).with(RefundCommandMqConstants.ROUTING_KEY);
    }

    @Bean
    public DirectExchange refundResultExchange() {
        return new DirectExchange(RefundResultMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue refundResultQueue() {
        return new Queue(RefundResultMqConstants.QUEUE, true);
    }

    @Bean
    public Binding refundResultBinding(@Qualifier("refundResultQueue") Queue refundResultQueue,
                                       @Qualifier("refundResultExchange") DirectExchange refundResultExchange) {
        return BindingBuilder.bind(refundResultQueue).to(refundResultExchange).with(RefundResultMqConstants.ROUTING_KEY);
    }

    @Bean
    public DirectExchange refundStockRollbackExchange() {
        return new DirectExchange(RefundResultMqConstants.STOCK_ROLLBACK_EXCHANGE, true, false);
    }

    @Bean
    public Queue refundStockRollbackQueue() {
        return new Queue(RefundResultMqConstants.STOCK_ROLLBACK_QUEUE, true);
    }

    @Bean
    public Binding refundStockRollbackBinding(@Qualifier("refundStockRollbackQueue") Queue refundStockRollbackQueue,
                                              @Qualifier("refundStockRollbackExchange") DirectExchange refundStockRollbackExchange) {
        return BindingBuilder.bind(refundStockRollbackQueue).to(refundStockRollbackExchange).with(RefundResultMqConstants.STOCK_ROLLBACK_ROUTING_KEY);
    }

    // ==================== 拼团到期 ====================

    @Bean
    public DirectExchange teamExpireExchange() {
        return new DirectExchange(TeamExpireMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue teamExpireQueue() {
        return new Queue(TeamExpireMqConstants.QUEUE, true);
    }

    @Bean
    public Binding teamExpireBinding(@Qualifier("teamExpireQueue") Queue teamExpireQueue,
                                     @Qualifier("teamExpireExchange") DirectExchange teamExpireExchange) {
        return BindingBuilder.bind(teamExpireQueue).to(teamExpireExchange).with(TeamExpireMqConstants.ROUTING_KEY);
    }

    // ==================== 通知分发（Fanout） ====================

    @Bean
    public FanoutExchange notificationFanoutExchange() {
        return new FanoutExchange(NotificationDispatchMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationInAppQueue() {
        return new Queue(NotificationDispatchMqConstants.IN_APP_QUEUE, true);
    }

    @Bean
    public Queue notificationSmsQueue() {
        return new Queue(NotificationDispatchMqConstants.SMS_QUEUE, true);
    }

    @Bean
    public Queue notificationEmailQueue() {
        return new Queue(NotificationDispatchMqConstants.EMAIL_QUEUE, true);
    }

    @Bean
    public Binding notificationInAppBinding(@Qualifier("notificationInAppQueue") Queue notificationInAppQueue,
                                            @Qualifier("notificationFanoutExchange") FanoutExchange notificationFanoutExchange) {
        return BindingBuilder.bind(notificationInAppQueue).to(notificationFanoutExchange);
    }

    @Bean
    public Binding notificationSmsBinding(@Qualifier("notificationSmsQueue") Queue notificationSmsQueue,
                                          @Qualifier("notificationFanoutExchange") FanoutExchange notificationFanoutExchange) {
        return BindingBuilder.bind(notificationSmsQueue).to(notificationFanoutExchange);
    }

    @Bean
    public Binding notificationEmailBinding(@Qualifier("notificationEmailQueue") Queue notificationEmailQueue,
                                            @Qualifier("notificationFanoutExchange") FanoutExchange notificationFanoutExchange) {
        return BindingBuilder.bind(notificationEmailQueue).to(notificationFanoutExchange);
    }

    // ==================== 邀请助力 ====================

    @Bean
    public DirectExchange inviteAssistExchange() {
        return new DirectExchange(InviteAssistMqConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue inviteAssistQueue() {
        return new Queue(InviteAssistMqConstants.QUEUE, true);
    }

    @Bean
    public Binding inviteAssistBinding(@Qualifier("inviteAssistQueue") Queue inviteAssistQueue,
                                       @Qualifier("inviteAssistExchange") DirectExchange inviteAssistExchange) {
        return BindingBuilder.bind(inviteAssistQueue).to(inviteAssistExchange).with(InviteAssistMqConstants.ROUTING_KEY);
    }
}
