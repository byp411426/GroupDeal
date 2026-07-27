package cn.byp.domain.dashboard.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 看板实时数据实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardDataEntity {

    /** 统计日期 yyyyMMdd */
    private String statDate;
    /** PLATFORM / MERCHANT / SHOP */
    private String scopeType;
    /** 作用域业务ID；平台为空 */
    private Long scopeId;
    /** 浏览 PV/UV */
    private long viewPv;
    private long viewUv;
    /** 锁单 PV/UV */
    private long lockPv;
    private long lockUv;
    /** 结算 PV/UV */
    private long settlementPv;
    private long settlementUv;
    /** 助力 PV/UV */
    private long assistPv;
    private long assistUv;
    /** 浏览→锁单转化率（%，保留2位） */
    private double lockConversionRate;
    /** 锁单→结算转化率（%，保留2位） */
    private double settlementConversionRate;

}
