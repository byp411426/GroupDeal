package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponTemplate {
    private Long id;
    private String templateCode;
    private String couponName;
    private String couponType;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal reduceAmount;
    private BigDecimal minPayAmount;
    private BigDecimal goodsAmountMax;
    private String applicableGoodsIds;
    private Integer stockTotal;
    private Integer issuedCount;
    private String validType;
    private Integer validDays;
    private Date validStartTime;
    private Date validEndTime;
    private Integer status;
    private Integer sortOrder;
    private Date createTime;
    private Date updateTime;
}
