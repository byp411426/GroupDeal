package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 实时看板数据应答
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardDataResponseDTO {

    private String statDate;
    /** PLATFORM / MERCHANT / SHOP */
    private String scopeType;
    private Long scopeId;
    private String scopeName;
    private long viewPv;
    private long viewUv;
    private long lockPv;
    private long lockUv;
    private long settlementPv;
    private long settlementUv;
    private long assistPv;
    private long assistUv;
    /** 浏览→锁单转化率 % */
    private double lockConversionRate;
    /** 锁单→结算转化率 % */
    private double settlementConversionRate;

}
