package cn.byp.domain.risk.model.entity;

import cn.byp.domain.risk.model.valobj.RiskLevelEnumVO;
import cn.byp.domain.risk.model.valobj.RiskTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 风控上下文
 * <p>
 * 作为责任链的请求参数和动态上下文，在各个 Handler 之间传递。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RiskControlContext {

    /** 用户ID */
    private String userId;
    /** 操作类型：LOCK_ORDER, SEND_FRIEND_REQUEST, JOIN_TEAM 等 */
    private String action;
    /** 客户端IP */
    private String clientIp;
    /** 设备指纹 */
    private String deviceId;
    /** User-Agent */
    private String userAgent;
    /** 请求来源 */
    private String source;
    /** 请求渠道 */
    private String channel;
    /** 时间戳 */
    private long timestamp;

    // ========== 责任链处理结果 ==========

    /** 风控等级 */
    private RiskLevelEnumVO riskLevel;
    /** 命中的风控类型 */
    private RiskTypeEnumVO riskType;
    /** 风控描述 */
    private String riskDesc;
    /** 是否已记录日志 */
    private boolean logged;

    /**
     * 标记命中风控
     */
    public void markRisk(RiskTypeEnumVO type, RiskLevelEnumVO level, String desc) {
        this.riskType = type;
        this.riskLevel = level;
        this.riskDesc = desc;
    }

    /**
     * 是否通过风控
     */
    public boolean isBlocked() {
        return null != riskLevel && riskLevel == RiskLevelEnumVO.BLOCK;
    }

}
