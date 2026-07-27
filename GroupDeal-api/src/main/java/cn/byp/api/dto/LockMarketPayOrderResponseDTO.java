package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 营销支付锁单应答对象
 * @create 2025-01-11 13:56
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LockMarketPayOrderResponseDTO {

    /** 预购订单ID */
    private String orderId;
    /** 拼团组队ID */
    private String teamId;
//    原始价格
    private BigDecimal originalPrice;
    /** 折扣金额 */
    private BigDecimal deductionPrice;
    /** 优惠券抵扣金额 */
    private BigDecimal couponDiscountPrice;

//    支付金额
    private BigDecimal payPrice;
    /** 用户优惠券ID */
    private String couponId;
    /** 优惠券名称 */
    private String couponName;
    /** 优惠券类型 */
    private String couponType;

    /** 交易订单状态 */
    private Integer tradeOrderStatus;

}
