package cn.byp.domain.social.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通知类型枚举
 */
@Getter
@AllArgsConstructor
public enum NotificationTypeEnumVO {

    FRIEND_REQUEST("FRIEND_REQUEST", "好友申请"),
    FRIEND_ACCEPT("FRIEND_ACCEPT", "好友通过"),
    PAYMENT_SUCCESS("PAYMENT_SUCCESS", "支付成功"),
    TEAM_SUCCESS("TEAM_SUCCESS", "拼团成功"),
    DELIVERY_SUCCESS("DELIVERY_SUCCESS", "发货成功"),
    TEAM_FAIL("TEAM_FAIL", "拼团失败"),
    REFUND_RESULT("REFUND_RESULT", "退款结果"),
    SYSTEM("SYSTEM", "系统通知"),
    LOTTERY("LOTTERY", "抽奖中奖"),
    INVITE("INVITE", "邀请奖励");

    private final String code;
    private final String desc;

}
