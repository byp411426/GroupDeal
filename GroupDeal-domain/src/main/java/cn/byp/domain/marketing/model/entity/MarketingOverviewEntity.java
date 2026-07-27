package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarketingOverviewEntity {
    private String userId;
    private Integer availablePoints;
    private Integer totalEarnedPoints;
    private Integer totalConsumePoints;
    private Integer drawCostPoints;
    private Integer availableCouponCount;
    private Integer totalDrawCount;
    private Integer nextMilestoneCount;
    private Integer nextMilestoneGap;
    private String nextMilestoneReward;
    private List<UserCouponEntity> couponList;
}
