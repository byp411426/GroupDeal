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
public class LotteryDrawResultEntity {
    private String drawOrderId;
    private Integer costPoints;
    private Integer availablePoints;
    private Integer totalDrawCount;
    private MarketingRewardEntity primaryReward;
    private List<MarketingRewardEntity> milestoneRewards;
}
