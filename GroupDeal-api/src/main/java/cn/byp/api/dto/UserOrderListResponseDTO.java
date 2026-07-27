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
    /** 商品名称 */
    private String goodsName;
    /** 原价 */
    private BigDecimal originalPrice;
    /** 优惠金额 */
    private BigDecimal deductionPrice;
    /** 优惠券抵扣金额 */
    private BigDecimal couponDiscountPrice;
    /** 实付金额 */
    private BigDecimal payPrice;
    /** 优惠券ID */
    private String couponId;
    /** 优惠券名称 */
    private String couponName;
    /** 优惠券类型 */
    private String couponType;
    /** 状态：0初始锁定、1消费完成、2用户退单 */
    private Integer status;
    /** 状态描述 */
    private String statusDesc;
    /** 发货状态；0未发货、1已发货 */
    private Integer deliveryStatus;
    /** 拼团状态；0拼团中、1完成、2失败 */
    private Integer teamStatus;
    /** 拼团目标人数 */
    private Integer targetCount;
    /** 已支付人数 */
    private Integer completeCount;
    /** 外部交易单号 */
    private String outTradeNo;
    /** 退款状态 */
    private String refundStatus;
    /** 退款状态描述 */
    private String refundStatusDesc;
    /** 是否可申请退单 */
    private Boolean canRefund;
    /** 退单按钮文案 */
    private String refundButtonText;
    /** 创建时间 */
    private Date createTime;
}
