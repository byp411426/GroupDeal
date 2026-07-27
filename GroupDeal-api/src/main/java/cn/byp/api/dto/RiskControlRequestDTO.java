package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 风控检查请求DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RiskControlRequestDTO {

    private String userId;
    private String action;
    private String clientIp;
    private String deviceId;
    private String userAgent;
    private String source;
    private String channel;

}
