package cn.byp.domain.invite.model.entity;

import cn.byp.domain.invite.model.valobj.UserTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 邀请助力上下文
 * <p>
 * 作为策略树的请求参数和动态上下文。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InviteAssistContext {

    /** 邀请人用户ID */
    private String inviterUserId;
    /** 被邀请人用户ID */
    private String inviteeUserId;
    /** 拼团组队ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;

    // ========== 策略树异步加载的数据 ==========

    /** 被邀请人是否为新用户 */
    private boolean newUser;
    /** 被邀请人是否为VIP */
    private boolean vipUser;
    /** 被邀请人的拼团次数 */
    private Integer inviteeGroupBuyCount;
    /** 用户类型 */
    private UserTypeEnumVO userType;

    // ========== 助力结果 ==========

    /** 助力奖励积分 */
    private Integer rewardPoints;
    /** 助力结果描述 */
    private String resultDesc;

}
