package cn.byp.domain.invite.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 助力状态枚举
 */
@Getter
@AllArgsConstructor
public enum AssistStatusEnumVO {

    PENDING("PENDING", "待处理"),
    SUCCESS("SUCCESS", "助力成功"),
    DUPLICATE("DUPLICATE", "重复助力"),
    FAILED("FAILED", "助力失败");

    private final String code;
    private final String desc;

}
