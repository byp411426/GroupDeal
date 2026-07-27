package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundOrderEntity {

    private String userId;
    private String outTradeNo;
    private String orderId;
    private String teamId;
    private Long activityId;
    private String goodsId;
    private Integer orderStatus;
    private Integer teamStatus;
    private Integer lockCount;
    private Integer completeCount;
    private Integer targetCount;
    private BigDecimal payPrice;
    private String couponId;
    private Date createTime;
    private Date outTradeTime;
}
