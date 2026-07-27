package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarketingRewardEntity {
    private String rewardType;
    private String rewardName;
    private String rewardDesc;
    private Integer rewardPoints;
    private String couponId;
}
