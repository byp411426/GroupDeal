package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 拼团交易命令实体
 * @create 2025-01-25 09:09
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
//入参
public class TradeLockRuleCommandEntity {

    /** 用户ID */
    private String userId;
    /** 拼团ID（参与拼团时不为空） */
    private String teamId;
    /** 活动ID */
    private Long activityId;

}
