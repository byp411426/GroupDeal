package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundStockReverseMessage {

    private String messageId;
    private String originMessageId;
    private String userId;
    private String outTradeNo;
    private String teamId;
    private Long activityId;
    private String goodsId;
    private Integer retryCount;
    private Date eventTime;
}
