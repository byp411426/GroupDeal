package cn.byp.domain.trade.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RefundSceneEnumVO {

    NO_PAY("NO_PAY", "未支付退单"),
    PAID_NOT_FORMED("PAID_NOT_FORMED", "已支付未成团退单"),
    PAID_AND_FORMED("PAID_AND_FORMED", "已支付已成团退单");

    private final String code;
    private final String desc;
}
