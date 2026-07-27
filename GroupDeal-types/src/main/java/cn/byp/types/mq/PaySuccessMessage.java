package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaySuccessMessage {

    private String messageId;
    private String orderId;
    private String userId;
    private String teamId;
    private Long activityId;
    private String groupBuyOrderId;
    private String goodsId;
    private String source;
    private String channel;
    private String outTradeNo;
    private String alipayTradeNo;
    private Date outTradeTime;
    private BigDecimal totalAmount;

}
