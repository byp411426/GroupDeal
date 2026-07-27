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
public class LotteryDrawOrder {
    private Long id;
    private String drawOrderId;
    private Long activityId;
    private String userId;
    private String source;
    private String channel;
    private Integer costPoints;
    private Integer drawCount;
    private Long awardId;
    private String awardDesc;
    private Integer grantedPoints;
    private String grantedCouponId;
    private String status;
    private Date createTime;
    private Date updateTime;
}
