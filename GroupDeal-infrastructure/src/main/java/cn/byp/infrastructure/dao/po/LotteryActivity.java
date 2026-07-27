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
public class LotteryActivity {
    private Long id;
    private String activityName;
    private Integer drawCostPoints;
    private Integer status;
    private Date startTime;
    private Date endTime;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
