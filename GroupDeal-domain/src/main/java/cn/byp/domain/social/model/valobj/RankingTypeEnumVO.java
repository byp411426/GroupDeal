package cn.byp.domain.social.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 排行榜类型枚举
 */
@Getter
@AllArgsConstructor
public enum RankingTypeEnumVO {

    GROUP_BUY_COUNT("group_buy_count", "拼团成功榜"),
    GROUP_BUY_AMOUNT("group_buy_amount", "拼团金额榜"),
    INVITE_COUNT("invite_count", "邀请好友榜"),
    FRIEND_COUNT("friend_count", "好友数量榜");

    private final String code;
    private final String desc;

}
