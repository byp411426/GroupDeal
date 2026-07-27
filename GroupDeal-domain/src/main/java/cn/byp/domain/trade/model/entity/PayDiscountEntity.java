package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PayDiscountEntity {

    /** 渠道 */
    private String source;
    /** 来源 */
    private String channel;
    /** 商品ID */
    private String goodsId;
    /** 商品名称 */
    private String goodsName;
    /** 原始价格 */
    private BigDecimal originalPrice;
    /** 折扣金额 */
    private BigDecimal deductionPrice;
    /** 优惠券ID */
    private String couponId;
    /** 优惠券名称 */
    private String couponName;
    /** 优惠券类型 */
    private String couponType;
    /** 优惠券抵扣金额 */
    private BigDecimal couponDiscountPrice;
//    支付金额
    private BigDecimal payPrice;
    /** 外部交易单号-确保外部调用唯一幂等 */
    private String outTradeNo;
    /** 回调通知地址 */
    private String notifyUrl;

}
