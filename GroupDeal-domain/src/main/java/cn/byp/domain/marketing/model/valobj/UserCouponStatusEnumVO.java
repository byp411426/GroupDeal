package cn.byp.domain.marketing.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum UserCouponStatusEnumVO {
    AVAILABLE("AVAILABLE", "可使用"),
    LOCKED("LOCKED", "已锁定"),
    USED("USED", "已使用"),
    EXPIRED("EXPIRED", "已过期");

    private String code;
    private String desc;
}
