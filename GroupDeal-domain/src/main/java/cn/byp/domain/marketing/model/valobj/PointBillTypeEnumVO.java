package cn.byp.domain.marketing.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum PointBillTypeEnumVO {
    LOGIN_GIFT("LOGIN_GIFT", "登录赠送"),
    CHECK_IN("CHECK_IN", "每日签到"),
    DRAW_CONSUME("DRAW_CONSUME", "抽奖消耗"),
    DRAW_AWARD("DRAW_AWARD", "抽奖返积分");

    private String code;
    private String desc;
}
