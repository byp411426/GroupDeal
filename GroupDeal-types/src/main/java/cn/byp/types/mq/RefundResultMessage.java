package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResultMessage {

    private String messageId;
    private String commandId;
    private String orderId;
    private String userId;
    private String refundRequestNo;
    private String refundChannelNo;
    private BigDecimal refundAmount;
    private Boolean success;
    private String refundStatus;
    private String refundScene;
    private String failReason;
    private Date refundTime;
    private Boolean needReverseStock;
    private Long activityId;
    private String teamId;
    private String goodsId;
}
