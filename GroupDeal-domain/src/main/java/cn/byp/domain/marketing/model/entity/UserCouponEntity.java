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
public class UserCouponEntity {
    private String couponId;
    private Long templateId;
    private String userId;
    private String couponName;
    private String couponType;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal reduceAmount;
    private BigDecimal minPayAmount;
    private BigDecimal goodsAmountMax;
    private String applicableGoodsIds;
    private String status;
    private Date validStartTime;
    private Date validEndTime;
    private String scopeDesc;
    private String discountDesc;
}
