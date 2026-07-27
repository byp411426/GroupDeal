package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 风控检查响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RiskControlResponseDTO {

    private Boolean passed;
    private String riskLevel;
    private String riskType;
    private String riskDesc;
    private Date checkTime;

}
