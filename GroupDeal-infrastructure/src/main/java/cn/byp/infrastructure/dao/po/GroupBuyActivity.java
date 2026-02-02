package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupBuyActivity implements Serializable { // 1. 加上接口

    // 2. 加上版本号
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 自增 (通常数据库是 bigint)
     */
    private Long id;

    /**
     * 活动ID (通常是 bigint)
     */
    private Long activityId;

    /**
     * 活动名称
     */
    private String activityName;

    /**
     * 来源
     */
    private String source;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 商品ID
     */
    private String goodsId;

    /**
     * 折扣ID
     */
    private String discountId;

    /**
     * 拼团方式（0自动成团、1达成目标拼团）
     * (建议用 Integer，方便做 == 0 这种判断)
     */
    private Integer groupType;

    /**
     * 拼团次数限制 (建议用 Integer)
     */
    private Integer takeLimitCount;

    /**
     * 拼团目标 (建议用 Integer)
     */
    private Integer target;

    /**
     * 拼团时长（分钟） (建议用 Integer)
     */
    private Integer validTime;

    /**
     * 活动状态（0创建、1生效、2过期、3废弃）
     * (建议用 Integer)
     */
    private Integer status;

    /**
     * 活动开始时间 (建议用 LocalDateTime)
     */
    private LocalDateTime startTime;

    /**
     * 活动结束时间 (建议用 LocalDateTime)
     */
    private LocalDateTime endTime;

    /**
     * 人群标签规则标识
     */
    private String tagId;

    /**
     * 人群标签规则范围（多选；1可见限制、2参与限制）
     */
    private String tagScope;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}