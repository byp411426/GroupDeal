package cn.byp.domain.risk.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 风控类型枚举
 */
@Getter
@AllArgsConstructor
public enum RiskTypeEnumVO {

    FREQUENCY("FREQUENCY", "频率限制"),
    DEVICE("DEVICE", "设备指纹"),
    BEHAVIOR("BEHAVIOR", "行为异常"),
    BLACKLIST("BLACKLIST", "黑名单");

    private final String code;
    private final String desc;

}
