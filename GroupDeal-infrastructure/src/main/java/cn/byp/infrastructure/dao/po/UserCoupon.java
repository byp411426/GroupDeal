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
public class UserCoupon {
    private Long id;
    private String couponId;
    private String userId;
    private Long templateId;
    private String status;
    private String lockOrderId;
    private String usedOrderId;
    private String grantSource;
    private String grantBizId;
    private Date validStartTime;
    private Date validEndTime;
    private Date useTime;
    private Date createTime;
    private Date updateTime;

    private String couponName;
    private String couponType;
    private BigDecimal discountRate;
    private BigDecimal thresholdAmount;
    private BigDecimal reduceAmount;
    private BigDecimal minPayAmount;
    private BigDecimal goodsAmountMax;
    private String applicableGoodsIds;
}
