package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 团内成员订单实体
 * <p>
 * 表示一个拼团中某个用户的订单信息，用于到期退款处理。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TeamMemberOrderEntity {

    /** 用户ID */
    private String userId;
    /** 外部交易单号 */
    private String outTradeNo;
    /** 订单ID */
    private String orderId;
    /** 商品ID */
    private String goodsId;
    /** 商品名称 */
    private String goodsName;
    /** 订单状态：0-初始锁定, 1-已支付, 2-已退款 */
    private Integer status;
    /** 优惠券ID */
    private String couponId;
    /** 支付金额 */
    private BigDecimal payPrice;
    /** 优惠券抵扣金额 */
    private BigDecimal couponDiscountPrice;

}
