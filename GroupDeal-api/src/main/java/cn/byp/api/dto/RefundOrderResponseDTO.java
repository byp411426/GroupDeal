package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundOrderResponseDTO {

    private String userId;
    private String outTradeNo;
    private String refundScene;
    private String refundStatus;
    private String refundStatusDesc;
    private Boolean accepted;
    private String message;
    private boolean success;
}
