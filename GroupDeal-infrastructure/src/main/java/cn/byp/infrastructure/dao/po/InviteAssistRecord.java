package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 邀请助力记录表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InviteAssistRecord {

    private Long id;
    /** 记录ID（雪花算法） */
    private String recordId;
    /** 邀请人用户ID */
    private String inviterUserId;
    /** 被邀请人用户ID */
    private String inviteeUserId;
    /** 拼团组队ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;
    /** 用户类型：NEW_USER / OLD_USER / VIP_USER */
    private String userType;
    /** 助力奖励积分 */
    private Integer rewardPoints;
    /** 助力状态：SUCCESS / DUPLICATE / FAILED */
    private String status;
    /** 创建时间 */
    private Date createTime;

}
