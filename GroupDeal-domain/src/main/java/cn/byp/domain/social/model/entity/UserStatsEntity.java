package cn.byp.domain.social.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 用户统计实体（用于排行榜）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserStatsEntity {

    private String userId;
    private Integer totalGroupBuyCount;
    private BigDecimal totalGroupBuyAmount;
    private Integer totalInviteCount;
    private Integer totalFriendCount;

}
