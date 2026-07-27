package cn.byp.domain.invite.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户类型枚举（用于策略树路由）
 */
@Getter
@AllArgsConstructor
public enum UserTypeEnumVO {

    NEW_USER("NEW_USER", "新用户"),
    OLD_USER("OLD_USER", "老用户"),
    VIP_USER("VIP_USER", "VIP用户");

    private final String code;
    private final String desc;

}
