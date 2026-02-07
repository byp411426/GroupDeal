package cn.byp.domain.activity.model.valobj;

import cn.byp.types.common.Constants;
import lombok.*;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Objects;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GroupBuyActivityDiscountVO {

    /**
     * 活动ID (通常是 bigint)
     */
    private Long activityId;

    /**
     * 活动名称
     */
    private String activityName;

    /**
     * 折扣配置
     */
    private GroupBuyDiscount  groupBuyDiscount;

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
    private Date startTime;

    /**
     * 活动结束时间 (建议用 LocalDateTime)
     */
    private Date endTime;

    /**
     * 人群标签规则标识
     */
    private String tagId;

    /**
     * 人群标签规则范围（多选；1可见限制、2参与限制）
     */
    private String tagScope;

    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class GroupBuyDiscount{

        /**
     * 折扣标题
     */
        private String discountName;

    /**
     * 折扣描述
     */
        private String discountDesc;

    /**
     * 折扣类型（0:base、1:tag）
     */
        private DiscountTypeEum discountType;

    /**
     * 营销优惠计划（ZJ:直减、MJ:满减、N元购）
     */
        private String marketPlan;

    /**
     * 营销优惠表达式
     */
        private String marketExpr;

    /**
     * 人群标签，特定优惠限定
     */
        private String tagId;
    }

    private boolean hasScope(String scopeFlag) {
        if (StringUtils.isBlank(this.tagScope)) return false;

        String[] parts = this.tagScope.split(Constants.SPLIT);
        for (String p : parts) {
            if (StringUtils.isBlank(p)) continue;
            if (scopeFlag.equals(p.trim())) return true;
        }
        return false;
        }

        //isvisible方法，只有tagscope就是有1这个值，表示存在isvisible限制，默认为false.如果没有这个值，直接放行，为true，因为没有这个限制
        // true = 没有限制，false = 有限制
        public boolean isVisible() {
            return !hasScope("1");
        }

        // true = 没有限制，false = 有限制
        //isenable方法，只有tagscope就是有2这个值，表示存在isenable限制，默认为false
        public boolean isEnable() {
            return !hasScope("2");
        }


}
