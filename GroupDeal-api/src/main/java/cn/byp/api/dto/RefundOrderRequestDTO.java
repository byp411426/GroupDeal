package cn.byp.api.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundOrderRequestDTO {

    private String userId;
    private String outTradeNo;
    private String refundReason;
    private String operator;
    private String triggerSource;
}
