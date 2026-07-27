package cn.byp.trigger.http;

import cn.byp.api.IRiskControlService;
import cn.byp.api.dto.RiskControlLogDTO;
import cn.byp.api.dto.RiskControlRequestDTO;
import cn.byp.api.dto.RiskControlResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.risk.model.entity.RiskControlContext;
import cn.byp.domain.risk.model.entity.RiskControlLogEntity;
import cn.byp.domain.risk.service.RiskControlService;
import cn.byp.types.enums.ResponseCode;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.po.User;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 风控服务控制器
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/risk/")
public class RiskControlController implements IRiskControlService {

    @Resource
    private RiskControlService riskControlService;

    @Resource
    private IUserDao userDao;

    @RequestMapping(value = "check", method = RequestMethod.POST)
    @Override
    public Response<RiskControlResponseDTO> check(@RequestBody RiskControlRequestDTO requestDTO) {
        try {
            log.info("风控检查 requestDTO:{}", JSON.toJSONString(requestDTO));
            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getAction())) {
                return Response.<RiskControlResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            RiskControlContext context = RiskControlContext.builder()
                    .userId(requestDTO.getUserId())
                    .action(requestDTO.getAction())
                    .clientIp(requestDTO.getClientIp())
                    .deviceId(requestDTO.getDeviceId())
                    .userAgent(requestDTO.getUserAgent())
                    .source(requestDTO.getSource())
                    .channel(requestDTO.getChannel())
                    .timestamp(System.currentTimeMillis())
                    .build();

            RiskControlContext result = riskControlService.check(context);

            RiskControlResponseDTO responseDTO = RiskControlResponseDTO.builder()
                    .passed(!result.isBlocked())
                    .riskLevel(null != result.getRiskLevel() ? result.getRiskLevel().getCode() : "PASS")
                    .riskType(null != result.getRiskType() ? result.getRiskType().getCode() : null)
                    .riskDesc(result.getRiskDesc())
                    .checkTime(new Date())
                    .build();

            return Response.<RiskControlResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(responseDTO)
                    .build();
        } catch (Exception e) {
            log.error("风控检查失败 requestDTO:{}", JSON.toJSONString(requestDTO), e);
            return Response.<RiskControlResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "logs", method = RequestMethod.GET)
    @Override
    public Response<List<RiskControlLogDTO>> queryRiskLogs(@RequestParam("userId") String userId,
                                                           @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        try {
            // P2-4: 权限收口——仅ADMIN角色可查风控日志
            User user = userDao.queryUserByUserId(userId);
            if (user == null || !"ADMIN".equals(user.getRole())) {
                return Response.<List<RiskControlLogDTO>>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("无权限：仅平台小二可查看风控日志")
                        .build();
            }
            if (StringUtils.isBlank(userId)) {
                return Response.<List<RiskControlLogDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }
            int queryLimit = null != limit && limit > 0 ? Math.min(limit, 100) : 50;
            List<RiskControlLogEntity> logs = riskControlService.queryRiskLogs(userId, queryLimit);
            List<RiskControlLogDTO> result = logs.stream().map(l -> RiskControlLogDTO.builder()
                    .logId(l.getLogId())
                    .userId(l.getUserId())
                    .action(l.getAction())
                    .clientIp(l.getClientIp())
                    .deviceId(l.getDeviceId())
                    .riskType(l.getRiskType())
                    .riskLevel(l.getRiskLevel())
                    .riskDesc(l.getRiskDesc())
                    .createTime(l.getCreateTime())
                    .build()).collect(Collectors.toList());

            return Response.<List<RiskControlLogDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询风控日志失败 userId:{}", userId, e);
            return Response.<List<RiskControlLogDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

}
