package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 用户订单实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserOrderEntity {

    /** 订单ID */
    private String orderId;
    /** 拼团ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;
    /** 商品ID */
    private String goodsId;
    /** 原始价格 */
    private BigDecimal originalPrice;
    /** 优惠金额 */
    private BigDecimal deductionPrice;
    /** 状态：0初始锁定、1消费完成、2用户退单 */
    private Integer status;
    /** 外部交易单号 */
    private String outTradeNo;
    /** 创建时间 */
    private Date createTime;
}
