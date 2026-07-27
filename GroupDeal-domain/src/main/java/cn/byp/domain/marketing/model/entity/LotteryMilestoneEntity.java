package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LotteryMilestoneEntity {
    private Long id;
    private Long activityId;
    private Integer milestoneCount;
    private String rewardType;
    private Long couponTemplateId;
    private Integer pointValue;
    private String rewardDesc;
}
