package cn.byp.domain.marketing.adapter.repository;

import cn.byp.domain.marketing.model.entity.*;

import java.util.List;

public interface IMarketingRepository {

    void initPointAccount(String userId);

    PointAccountEntity queryPointAccount(String userId);

    boolean addPoints(String userId, int points, String bizId, String billType, String remark);

    boolean deductPoints(String userId, int points, String bizId, String billType, String remark);

    boolean hasPointBill(String bizId);

    LotteryActivityEntity queryActiveLotteryActivity();

    List<LotteryAwardEntity> queryLotteryAwardList(Long activityId);

    CouponTemplateEntity queryCouponTemplate(Long templateId);

    boolean reserveAwardStock(Long awardId);

    boolean reserveCouponTemplateStock(Long templateId);

    String issueCoupon(String userId, Long templateId, String grantSource, String grantBizId);

    List<UserCouponEntity> queryAvailableUserCoupons(String userId, Integer limit);

    Integer countAvailableUserCoupons(String userId);

    UserCouponEntity queryUserCoupon(String userId, String couponId);

    boolean lockCoupon(String userId, String couponId, String orderId);

    boolean useCoupon(String userId, String couponId, String orderId);

    boolean releaseCoupon(String userId, String couponId, String orderId);

    Integer increaseUserDrawCount(Long activityId, String userId, Integer costPoints);

    Integer queryUserDrawCount(Long activityId, String userId);

    List<LotteryMilestoneEntity> queryReachableUnclaimedMilestones(Long activityId, String userId, Integer totalDrawCount);

    boolean grantMilestoneReward(Long activityId, Long milestoneId, String userId, String drawOrderId, String rewardDesc, String couponId, Integer grantedPoints);

    void createDrawOrder(String drawOrderId, Long activityId, String userId, String source, String channel, Integer costPoints);

    void completeDrawOrder(String drawOrderId, Integer drawCount, Long awardId, String awardDesc, Integer grantedPoints, String grantedCouponId, String status);

    boolean isUserBlocked(String userId, String blockType);
}
