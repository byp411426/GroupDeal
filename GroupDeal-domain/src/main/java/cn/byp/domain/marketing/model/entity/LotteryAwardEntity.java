package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LotteryAwardEntity {
    private Long id;
    private Long activityId;
    private String awardName;
    private String awardDesc;
    private String awardType;
    private Integer awardValue;
    private Long couponTemplateId;
    private Integer probabilityWeight;
    private Integer stockTotal;
    private Integer stockUsed;
    private Long fallbackAwardId;
}
