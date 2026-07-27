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
public class LotteryUserMilestone {
    private Long id;
    private Long activityId;
    private Long milestoneId;
    private String userId;
    private String drawOrderId;
    private String rewardDesc;
    private String grantedCouponId;
    private Integer grantedPoints;
    private Date createTime;
}
