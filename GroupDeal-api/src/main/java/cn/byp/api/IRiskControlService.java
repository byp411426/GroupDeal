package cn.byp.api;

import cn.byp.api.dto.RiskControlLogDTO;
import cn.byp.api.dto.RiskControlRequestDTO;
import cn.byp.api.dto.RiskControlResponseDTO;
import cn.byp.api.response.Response;

import java.util.List;

/**
 * 风控服务 API 接口
 */
public interface IRiskControlService {

    /**
     * 执行风控检查
     */
    Response<RiskControlResponseDTO> check(RiskControlRequestDTO requestDTO);

    /**
     * 查询用户风控日志
     */
    Response<List<RiskControlLogDTO>> queryRiskLogs(String userId, Integer limit);

}
