package cn.byp.infrastructure.dao.po;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardBusinessMetric {
    private Long dimensionId;
    private String dimensionName;
    private Long merchantId;
    private Long shopId;
    private Long categoryId;
    private Long spuId;
    private Long lockOrders;
    private Long paidOrders;
    private Long paidUsers;
    private Long teamSuccessOrders;
    private Long deliveredOrders;
    private BigDecimal gmv;
}
