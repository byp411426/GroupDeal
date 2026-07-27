package cn.byp.domain.risk.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 风控日志实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RiskControlLogEntity {

    private String logId;
    private String userId;
    private String action;
    private String clientIp;
    private String deviceId;
    private String riskType;
    private String riskLevel;
    private String riskDesc;
    private Date createTime;

}
