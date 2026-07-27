package cn.byp.domain.marketing.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum CouponTypeEnumVO {
    PERCENTAGE("PERCENTAGE", "折扣券"),
    FULL_REDUCTION("FULL_REDUCTION", "满减券"),
    DIRECT_REDUCTION("DIRECT_REDUCTION", "立减券"),
    FREE_ORDER("FREE_ORDER", "免单券");

    private String code;
    private String desc;

    public static CouponTypeEnumVO valueOfCode(String code) {
        for (CouponTypeEnumVO value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown coupon type: " + code);
    }
}
