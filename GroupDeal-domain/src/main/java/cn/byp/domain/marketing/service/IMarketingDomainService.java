package cn.byp.domain.marketing.service;

import cn.byp.domain.marketing.model.entity.AvailableCouponsEntity;
import cn.byp.domain.marketing.model.entity.CouponSettlementEntity;
import cn.byp.domain.marketing.model.entity.CheckInResultEntity;
import cn.byp.domain.marketing.model.entity.LotteryDrawResultEntity;
import cn.byp.domain.marketing.model.entity.MarketingOverviewEntity;

import java.math.BigDecimal;

public interface IMarketingDomainService {

    void grantLoginPoints(String userId);

    CheckInResultEntity checkIn(String userId);

    MarketingOverviewEntity queryOverview(String userId);

    LotteryDrawResultEntity drawLottery(String userId, String source, String channel);

    CouponSettlementEntity evaluateCoupon(String userId, String couponId, String goodsId, BigDecimal amount, String source, String channel);

    /**
     * 按商品与金额预览用户可用/不可用优惠券，并给出预计实付。
     */
    AvailableCouponsEntity queryAvailableCoupons(String userId, String goodsId, BigDecimal amount, String source, String channel);
}
