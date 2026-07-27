package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DrawLotteryResponseDTO {
    private String drawOrderId;
    private Integer costPoints;
    private Integer availablePoints;
    private Integer totalDrawCount;
    private MarketingRewardDTO primaryReward;
    private List<MarketingRewardDTO> milestoneRewards;
}
