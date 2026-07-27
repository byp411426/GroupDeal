package cn.byp.domain.marketing.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum MarketingBlockTypeEnumVO {
    ALL("ALL"),
    LOTTERY("LOTTERY"),
    COUPON("COUPON");

    private String code;
}
