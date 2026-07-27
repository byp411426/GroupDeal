package cn.byp.domain.marketing.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum AwardTypeEnumVO {
    POINT("POINT", "积分"),
    COUPON("COUPON", "优惠券");

    private String code;
    private String desc;

    public static AwardTypeEnumVO valueOfCode(String code) {
        for (AwardTypeEnumVO value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown award type: " + code);
    }
}
