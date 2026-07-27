package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 拼团到期处理上下文
 * <p>
 * 作为责任链的请求参数和动态上下文，在各个 Handler 之间传递。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TeamExpireContext {

    /** 拼团组队ID */
    private String teamId;
    /** 活动ID */
    private Long activityId;
    /** 目标人数 */
    private Integer targetCount;
    /** 完成人数 */
    private Integer completeCount;
    /** 锁单人数 */
    private Integer lockCount;
    /** 拼团有效结束时间 */
    private Date validEndTime;
    /** 团内成员订单列表 */
    private List<TeamMemberOrderEntity> members;

    // ========== 责任链处理状态标记 ==========

    /** 团状态是否已更新为失败 */
    private boolean teamStatusUpdated;
    /** 库存是否已回补 */
    private boolean stockReversed;
    /** 优惠券是否已释放 */
    private boolean couponsReleased;
    /** 订单是否已退款 */
    private boolean ordersRefunded;
    /** 是否已发送通知 */
    private boolean notified;

}
