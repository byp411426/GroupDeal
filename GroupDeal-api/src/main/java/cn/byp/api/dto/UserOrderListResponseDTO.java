package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 用户订单列表响应对象
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserOrderListResponseDTO {
    /** 订单ID */
    private String orderId;
    /** 拼团ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;
    /** 商品ID */
    private String goodsId;
    /** 原价 */
    private BigDecimal originalPrice;
    /** 优惠金额 */
    private BigDecimal deductionPrice;
    /** 状态：0初始锁定、1消费完成、2用户退单 */
    private Integer status;
    /** 状态描述 */
    private String statusDesc;
    /** 外部交易单号 */
    private String outTradeNo;
    /** 创建时间 */
    private Date createTime;
}
