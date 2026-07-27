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
public class LotteryAward {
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
    private Integer status;
    private Integer sortOrder;
    private Date createTime;
    private Date updateTime;
}
