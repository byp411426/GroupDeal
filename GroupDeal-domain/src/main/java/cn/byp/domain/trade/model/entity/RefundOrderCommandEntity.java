package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundOrderCommandEntity {

    private String userId;
    private String outTradeNo;
    private String messageId;
    private String requestId;
    private String refundReason;
    private String operator;
    private String triggerSource;
}
