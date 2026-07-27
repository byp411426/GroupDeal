package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 用户统计数据表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserStats {

    private Long id;
    private String userId;
    private Integer totalGroupBuyCount;
    private BigDecimal totalGroupBuyAmount;
    private Integer totalInviteCount;
    private Integer totalFriendCount;
    private Date createTime;
    private Date updateTime;

}
