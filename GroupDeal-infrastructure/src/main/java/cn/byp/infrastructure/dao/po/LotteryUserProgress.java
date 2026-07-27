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
public class LotteryUserProgress {
    private Long id;
    private Long activityId;
    private String userId;
    private Integer totalDrawCount;
    private Integer totalCostPoints;
    private Date lastDrawTime;
    private Date createTime;
    private Date updateTime;
}
