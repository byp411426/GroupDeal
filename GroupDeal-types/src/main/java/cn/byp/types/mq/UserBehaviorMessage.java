package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户行为埋点消息
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserBehaviorMessage {

    private String messageId;
    /** 用户ID */
    private String userId;
    /** 行为类型：VIEW/LOCK/SETTLEMENT/ASSIST */
    private String behaviorType;
    /** 商品ID（可空） */
    private String goodsId;
    /** 商品SPU ID（可空） */
    private Long spuId;
    /** 平台品类ID（可空） */
    private Long categoryId;
    /** 商品所属商家ID（可空，老消息兼容） */
    private Long merchantId;
    /** 商品所属店铺ID（可空，老消息兼容） */
    private Long shopId;
    /** 活动ID（可空） */
    private Long activityId;
    /** 拼团组队ID（可空） */
    private String teamId;
    /** 渠道来源（可空） */
    private String source;
    private String channel;
    /** REAL / MOCK / TEST；正式看板只统计 REAL */
    private String dataType;
    /** 行为发生时间 */
    private Date occurTime;

}
