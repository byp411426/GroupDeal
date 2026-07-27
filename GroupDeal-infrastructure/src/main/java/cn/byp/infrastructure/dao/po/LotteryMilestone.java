package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LotteryMilestone {
    private Long id;
    private Long activityId;
    private Integer milestoneCount;
    private String rewardType;
    private Long couponTemplateId;
    private Integer pointValue;
    private String rewardDesc;
    private Integer status;
    private Integer sortOrder;
    private Date createTime;
    private Date updateTime;
}
