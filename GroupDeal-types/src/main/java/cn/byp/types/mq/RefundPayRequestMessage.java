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
public class RefundPayRequestMessage {

    private String messageId;
    private String userId;
    private String outTradeNo;
    private String teamId;
    private Long activityId;
    private String goodsId;
    private BigDecimal refundAmount;
    private String refundReason;
    private Integer retryCount;
    private Date eventTime;
}
