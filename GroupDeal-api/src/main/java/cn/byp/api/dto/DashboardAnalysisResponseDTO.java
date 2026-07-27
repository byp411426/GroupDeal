package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 经营分析看板：订单事实来自 MySQL，浏览/锁单实时行为来自 Kafka + Redis v2。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardAnalysisResponseDTO {

    private String scopeType;
    private Long scopeId;
    private String scopeName;
    private String startDate;
    private String endDate;
    private Metric overview;
    private List<Metric> categories;
    private List<Metric> products;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Metric {
        private Long dimensionId;
        private String dimensionName;
        private Long merchantId;
        private Long shopId;
        private Long categoryId;
        private Long spuId;
        private long viewPv;
        private long viewUv;
        private long lockPv;
        private long lockUv;
        private long lockOrders;
        private long paidOrders;
        private long paidUsers;
        private long teamSuccessOrders;
        private long deliveredOrders;
        private BigDecimal gmv;
        private double payConversionRate;
        private double teamSuccessRate;
    }
}
