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
public class RefundStockRollbackMessage {

    private String messageId;
    private String commandId;
    private String orderId;
    private String userId;
    private Long activityId;
    private String teamId;
    private String goodsId;
    private Date eventTime;
    private String reason;
}
