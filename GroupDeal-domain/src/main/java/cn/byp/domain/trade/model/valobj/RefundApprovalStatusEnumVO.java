package cn.byp.domain.trade.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RefundApprovalStatusEnumVO {

    PENDING(0, "待审核"),
    APPROVED(1, "已审核通过"),
    REJECTED(2, "已驳回");

    private final Integer code;
    private final String desc;

    public static RefundApprovalStatusEnumVO valueOf(Integer code) {
        if (null == code) {
            return PENDING;
        }
        for (RefundApprovalStatusEnumVO item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return PENDING;
    }
}
