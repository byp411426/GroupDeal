package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarketingRewardDTO {
    private String rewardType;
    private String rewardName;
    private String rewardDesc;
    private Integer rewardPoints;
    private String couponId;
}
