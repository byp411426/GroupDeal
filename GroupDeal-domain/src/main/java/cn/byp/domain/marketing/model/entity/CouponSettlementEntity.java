package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponSettlementEntity {

    private String couponId;
    private String couponName;
    private String couponType;
    private BigDecimal couponDiscountPrice;
    private BigDecimal payPrice;
    private String ruleDesc;

}
