package cn.byp.domain.trade.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RefundMessageTypeEnumVO {

    REFUND_COMMAND("REFUND_COMMAND", "退款指令"),
    STOCK_ROLLBACK("STOCK_ROLLBACK", "库存回补");

    private final String code;
    private final String desc;

    public static RefundMessageTypeEnumVO valueOfCode(String code) {
        for (RefundMessageTypeEnumVO item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return REFUND_COMMAND;
    }
}
