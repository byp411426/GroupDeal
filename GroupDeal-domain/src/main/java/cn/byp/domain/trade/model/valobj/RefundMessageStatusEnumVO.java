package cn.byp.domain.trade.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RefundMessageStatusEnumVO {

    INIT(0, "待发送"),
    SEND_SUCCESS(1, "发送成功"),
    CONSUMED(2, "消费完成"),
    SEND_FAIL(3, "发送失败");

    private final Integer code;
    private final String desc;
}
