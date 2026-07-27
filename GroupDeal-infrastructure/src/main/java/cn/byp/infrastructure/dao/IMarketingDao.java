package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface IMarketingDao {

    PointAccount queryPointAccount(@Param("userId") String userId);

    int insertPointAccount(PointAccount pointAccount);

    PointBill queryPointBillByBizId(@Param("bizId") String bizId);

    int updateAddPoints(@Param("userId") String userId, @Param("points") Integer points);

    int updateDeductPoints(@Param("userId") String userId, @Param("points") Integer points);

    int insertPointBill(PointBill pointBill);

    LotteryActivity queryActiveLotteryActivity(@Param("now") Date now);

    List<LotteryAward> queryLotteryAwardList(@Param("activityId") Long activityId);

    int updateAwardStock(@Param("awardId") Long awardId);

    CouponTemplate queryCouponTemplate(@Param("templateId") Long templateId);

    int updateCouponTemplateIssuedCount(@Param("templateId") Long templateId);

    int insertUserCoupon(UserCoupon userCoupon);

    List<UserCoupon> queryAvailableUserCoupons(@Param("userId") String userId, @Param("limit") Integer limit);

    Integer countAvailableUserCoupons(@Param("userId") String userId);

    UserCoupon queryUserCoupon(@Param("userId") String userId, @Param("couponId") String couponId);

    int lockUserCoupon(@Param("userId") String userId, @Param("couponId") String couponId, @Param("orderId") String orderId);

    int useUserCoupon(@Param("userId") String userId, @Param("couponId") String couponId, @Param("orderId") String orderId);

    int releaseUserCoupon(@Param("userId") String userId, @Param("couponId") String couponId, @Param("orderId") String orderId);

    LotteryUserProgress queryLotteryUserProgress(@Param("activityId") Long activityId, @Param("userId") String userId);

    int insertLotteryUserProgress(LotteryUserProgress lotteryUserProgress);

    int updateLotteryUserProgressIncrement(@Param("activityId") Long activityId, @Param("userId") String userId, @Param("costPoints") Integer costPoints, @Param("lastDrawTime") Date lastDrawTime);

    List<LotteryMilestone> queryReachableUnclaimedMilestones(@Param("activityId") Long activityId, @Param("userId") String userId, @Param("totalDrawCount") Integer totalDrawCount);

    int insertLotteryUserMilestone(LotteryUserMilestone lotteryUserMilestone);

    int insertLotteryDrawOrder(LotteryDrawOrder lotteryDrawOrder);

    int updateLotteryDrawOrder(@Param("drawOrderId") String drawOrderId,
                               @Param("drawCount") Integer drawCount,
                               @Param("awardId") Long awardId,
                               @Param("awardDesc") String awardDesc,
                               @Param("grantedPoints") Integer grantedPoints,
                               @Param("grantedCouponId") String grantedCouponId,
                               @Param("status") String status);

    UserBlacklist queryUserBlacklist(@Param("userId") String userId, @Param("blockType") String blockType);
}
