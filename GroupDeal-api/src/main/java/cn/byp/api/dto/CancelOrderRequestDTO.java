package cn.byp.api.dto;

import lombok.Data;

/**
 * 取消订单请求对象
 */
@Data
public class CancelOrderRequestDTO {
    /** 用户ID */
    private String userId;
    /** 外部交易单号 */
    private String outTradeNo;
}
