package cn.byp.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户行为类型枚举
 */
@Getter
@AllArgsConstructor
public enum UserBehaviorTypeEnum {

    VIEW("VIEW", "商品浏览"),
    LOCK("LOCK", "锁单"),
    SETTLEMENT("SETTLEMENT", "结算成团"),
    ASSIST("ASSIST", "邀请助力");

    private final String code;
    private final String desc;

}
