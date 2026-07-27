package cn.byp.infrastructure.dao.po;

import cn.byp.infrastructure.dao.po.base.Page;
import lombok.*;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 用户拼单明细
 * @create 2025-01-11 08:42
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GroupBuyOrderList extends Page {


    /** 自增ID */
    private Long id;
    /** 用户ID */
    private String userId;
    /** 拼单组队ID */
    private String teamId;
    /** 订单ID */
    private String orderId;
    /** 活动ID */
    private Long activityId;
    /** 活动开始时间 */
    private Date startTime;
    /** 活动结束时间 */
    private Date endTime;
    /** 商品ID */
    private String goodsId;
    /** 商品名称 */
    private String goodsName;
    /** 渠道 */
    private String source;
    /** 来源 */
    private String channel;
    /** 原始价格 */
    private BigDecimal originalPrice;
    /** 折扣金额 */
    private BigDecimal deductionPrice;
    /** 优惠券抵扣金额 */
    private BigDecimal couponDiscountPrice;
    /** 支付金额 */
    private BigDecimal payPrice;
    /** 用户优惠券ID */
    private String couponId;
    /** 优惠券名称 */
    private String couponName;
    /** 优惠券类型 */
    private String couponType;
    /** 状态；0初始锁定、1消费完成 */
    private Integer status;
    /** 外部交易单号-确保外部调用唯一幂等 */
    private String outTradeNo;
    /** 外部交易时间 */
    private Date outTradeTime;
    /** 发货状态；0未发货、1已发货 */
    private Integer deliveryStatus;
    /** 发货时间 */
    private Date deliveryTime;
    /** 发货备注 */
    private String deliveryMsg;
    /** 拼团状态 */
    private Integer teamStatus;
    /** 拼团目标人数 */
    private Integer targetCount;
    /** 锁单人数 */
    private Integer lockCount;
    /** 已支付人数 */
    private Integer completeCount;
    /** 唯一业务ID */
    private String bizId;
    /** 创建时间 */
    private Date createTime;
    /** 更新时间 */
    private Date updateTime;
    /** 是否mock数据（0否、1是） */
    private Integer isMock;
}
