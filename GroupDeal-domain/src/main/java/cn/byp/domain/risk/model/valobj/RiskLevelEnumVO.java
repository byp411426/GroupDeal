package cn.byp.domain.risk.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 风控等级枚举
 */
@Getter
@AllArgsConstructor
public enum RiskLevelEnumVO {

    PASS("PASS", "通过"),
    WARN("WARN", "警告"),
    BLOCK("BLOCK", "拦截");

    private final String code;
    private final String desc;

}
