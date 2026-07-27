package cn.byp.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.management.loading.MLetContent;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum ResponseCode {

    SUCCESS("0000", "成功"),
    UN_ERROR("0001", "未知失败"),
    ILLEGAL_PARAMETER("0002", "非法参数"),
    INDEX_EXCEPTION("0003", "唯一索引冲突"),
    UPDATE_ZERO("0004", "更新记录为0"),
    HTTP_EXCEPTION("0005", "HTTP接口调用异常"),

    E0001("E0001", "不存在对应的折扣计算服务"),
    E0002("E0002", "无拼团营销配置"),
    E0003("E0003", "拼团活动降级拦截"),
    E0004("E0004", "拼团活动切量拦截"),
    E0005("E0005", "拼团组队失败，记录更新为0"),
    E0006("E0006", "拼团组队完结，锁单量已达成"),
    E0007("E0007", "拼团人群限定，不可参与"),

    E0101("E0101", "拼团活动未生效"),
    E0102("E0102", "不在拼团活动有效时间内"),
    E0103("E0103", "当前用户参与此拼团次数已达上限"),
    E0104("E0104", "不存在的外部交易单号或用户已退单"),
    E0105("E0105", "SC渠道黑名单拦截"),
    E0106("E0106", "订单交易时间不在拼团有效时间范围内"),
    E0107("E0107", "不允许加入自己发起或已参与的拼团队伍"),
    E0108("E0108", "订单已超时未支付，系统已自动关闭"),

    E0201("E0201", "当前暂无可用抽奖活动"),
    E0202("E0202", "当前积分不足，无法抽奖"),
    E0203("E0203", "当前暂无可发放奖品"),
    E0204("E0204", "当前用户被营销黑名单拦截"),
    E0205("E0205", "不存在对应的优惠券模板"),
    E0206("E0206", "优惠券库存不足"),
    E0207("E0207", "当前优惠券不可用或不满足使用条件"),
    E0208("E0208", "当前优惠券锁定或核销失败，请稍后重试"),

    ;

    private String code;
    private String info;
}
