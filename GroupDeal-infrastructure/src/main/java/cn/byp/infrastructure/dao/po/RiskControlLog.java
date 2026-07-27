package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 风控日志表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RiskControlLog {

    private Long id;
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
