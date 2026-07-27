package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AvailableCouponItemEntity {
    private String couponId;
    private String couponName;
    private String couponType;
    private String discountDesc;
    private Date validEndTime;
    private String scopeDesc;
    private String status;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal reduceAmount;
    private BigDecimal minPayAmount;
    private BigDecimal goodsAmountMax;
    private String applicableGoodsIds;
    private boolean applicable;
    private String reason;
    private BigDecimal couponDiscountPrice;
    private BigDecimal estimatedPayPrice;
}
