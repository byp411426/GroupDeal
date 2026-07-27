package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.marketing.adapter.repository.IMarketingRepository;
import cn.byp.domain.marketing.model.entity.*;
import cn.byp.domain.marketing.model.valobj.CouponTypeEnumVO;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import cn.byp.infrastructure.dao.IMarketingDao;
import cn.byp.infrastructure.dao.po.*;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Repository
public class MarketingRepository implements IMarketingRepository {

    @Resource
    private IMarketingDao marketingDao;

    @Override
    public void initPointAccount(String userId) {
        PointAccount pointAccount = marketingDao.queryPointAccount(userId);
        if (pointAccount != null) {
            return;
        }
        marketingDao.insertPointAccount(PointAccount.builder()
                .userId(userId)
                .totalEarnedPoints(0)
                .totalConsumePoints(0)
                .availablePoints(0)
                .frozenPoints(0)
                .status(1)
                .build());
    }

    @Override
    public PointAccountEntity queryPointAccount(String userId) {
        return toPointAccountEntity(marketingDao.queryPointAccount(userId));
    }

    @Override
    public boolean addPoints(String userId, int points, String bizId, String billType, String remark) {
        PointBill existBill = marketingDao.queryPointBillByBizId(bizId);
        if (existBill != null) {
            return true;
        }

        PointAccount beforeAccount = marketingDao.queryPointAccount(userId);
        if (beforeAccount == null) {
            initPointAccount(userId);
            beforeAccount = marketingDao.queryPointAccount(userId);
        }

        int updateCount = marketingDao.updateAddPoints(userId, points);
        if (updateCount != 1) {
            return false;
        }

        PointAccount afterAccount = marketingDao.queryPointAccount(userId);
        marketingDao.insertPointBill(PointBill.builder()
                .bizId(bizId)
                .userId(userId)
                .billType(billType)
                .changePoints(points)
                .beforeAvailablePoints(beforeAccount.getAvailablePoints())
                .afterAvailablePoints(afterAccount.getAvailablePoints())
                .remark(remark)
                .build());
        return true;
    }

    @Override
    public boolean deductPoints(String userId, int points, String bizId, String billType, String remark) {
        PointBill existBill = marketingDao.queryPointBillByBizId(bizId);
        if (existBill != null) {
            return true;
        }

        PointAccount beforeAccount = marketingDao.queryPointAccount(userId);
        if (beforeAccount == null) {
            initPointAccount(userId);
            beforeAccount = marketingDao.queryPointAccount(userId);
        }

        int updateCount = marketingDao.updateDeductPoints(userId, points);
        if (updateCount != 1) {
            return false;
        }

        PointAccount afterAccount = marketingDao.queryPointAccount(userId);
        marketingDao.insertPointBill(PointBill.builder()
                .bizId(bizId)
                .userId(userId)
                .billType(billType)
                .changePoints(-points)
                .beforeAvailablePoints(beforeAccount.getAvailablePoints())
                .afterAvailablePoints(afterAccount.getAvailablePoints())
                .remark(remark)
                .build());
        return true;
    }

    @Override
    public boolean hasPointBill(String bizId) {
        return marketingDao.queryPointBillByBizId(bizId) != null;
    }

    @Override
    public LotteryActivityEntity queryActiveLotteryActivity() {
        return toLotteryActivityEntity(marketingDao.queryActiveLotteryActivity(new Date()));
    }

    @Override
    public List<LotteryAwardEntity> queryLotteryAwardList(Long activityId) {
        List<LotteryAward> lotteryAwards = marketingDao.queryLotteryAwardList(activityId);
        List<LotteryAwardEntity> entityList = new ArrayList<>();
        if (lotteryAwards == null) {
            return entityList;
        }
        for (LotteryAward lotteryAward : lotteryAwards) {
            entityList.add(toLotteryAwardEntity(lotteryAward));
        }
        return entityList;
    }

    @Override
    public CouponTemplateEntity queryCouponTemplate(Long templateId) {
        return toCouponTemplateEntity(marketingDao.queryCouponTemplate(templateId));
    }

    @Override
    public boolean reserveAwardStock(Long awardId) {
        return marketingDao.updateAwardStock(awardId) == 1;
    }

    @Override
    public boolean reserveCouponTemplateStock(Long templateId) {
        return marketingDao.updateCouponTemplateIssuedCount(templateId) == 1;
    }

    @Override
    public String issueCoupon(String userId, Long templateId, String grantSource, String grantBizId) {
        CouponTemplate couponTemplate = marketingDao.queryCouponTemplate(templateId);
        if (couponTemplate == null) {
            throw new AppException(ResponseCode.E0205);
        }
        boolean reserved = reserveCouponTemplateStock(templateId);
        if (!reserved) {
            throw new AppException(ResponseCode.E0206);
        }
        Date[] validTimeRange = buildValidTimeRange(couponTemplate);
        String couponId = SnowflakeIdGenerator.getInstance().nextIdStr();
        marketingDao.insertUserCoupon(UserCoupon.builder()
                .couponId(couponId)
                .userId(userId)
                .templateId(templateId)
                .status("AVAILABLE")
                .grantSource(grantSource)
                .grantBizId(grantBizId)
                .validStartTime(validTimeRange[0])
                .validEndTime(validTimeRange[1])
                .build());
        return couponId;
    }

    @Override
    public List<UserCouponEntity> queryAvailableUserCoupons(String userId, Integer limit) {
        List<UserCoupon> userCoupons = marketingDao.queryAvailableUserCoupons(userId, limit);
        List<UserCouponEntity> entityList = new ArrayList<>();
        if (userCoupons == null) {
            return entityList;
        }
        for (UserCoupon userCoupon : userCoupons) {
            entityList.add(toUserCouponEntity(userCoupon));
        }
        return entityList;
    }

    @Override
    public Integer countAvailableUserCoupons(String userId) {
        Integer count = marketingDao.countAvailableUserCoupons(userId);
        return count == null ? 0 : count;
    }

    @Override
    public UserCouponEntity queryUserCoupon(String userId, String couponId) {
        return toUserCouponEntity(marketingDao.queryUserCoupon(userId, couponId));
    }

    @Override
    public boolean lockCoupon(String userId, String couponId, String orderId) {
        return marketingDao.lockUserCoupon(userId, couponId, orderId) == 1;
    }

    @Override
    public boolean useCoupon(String userId, String couponId, String orderId) {
        return marketingDao.useUserCoupon(userId, couponId, orderId) == 1;
    }

    @Override
    public boolean releaseCoupon(String userId, String couponId, String orderId) {
        return marketingDao.releaseUserCoupon(userId, couponId, orderId) == 1;
    }

    @Override
    public Integer increaseUserDrawCount(Long activityId, String userId, Integer costPoints) {
        LotteryUserProgress lotteryUserProgress = marketingDao.queryLotteryUserProgress(activityId, userId);
        if (lotteryUserProgress == null) {
            marketingDao.insertLotteryUserProgress(LotteryUserProgress.builder()
                    .activityId(activityId)
                    .userId(userId)
                    .totalDrawCount(0)
                    .totalCostPoints(0)
                    .lastDrawTime(new Date())
                    .build());
        }
        marketingDao.updateLotteryUserProgressIncrement(activityId, userId, costPoints, new Date());
        LotteryUserProgress after = marketingDao.queryLotteryUserProgress(activityId, userId);
        return after == null ? 0 : after.getTotalDrawCount();
    }

    @Override
    public Integer queryUserDrawCount(Long activityId, String userId) {
        LotteryUserProgress lotteryUserProgress = marketingDao.queryLotteryUserProgress(activityId, userId);
        return lotteryUserProgress == null ? 0 : lotteryUserProgress.getTotalDrawCount();
    }

    @Override
    public List<LotteryMilestoneEntity> queryReachableUnclaimedMilestones(Long activityId, String userId, Integer totalDrawCount) {
        List<LotteryMilestone> milestoneList = marketingDao.queryReachableUnclaimedMilestones(activityId, userId, totalDrawCount);
        List<LotteryMilestoneEntity> entityList = new ArrayList<>();
        if (milestoneList == null) {
            return entityList;
        }
        for (LotteryMilestone milestone : milestoneList) {
            entityList.add(toLotteryMilestoneEntity(milestone));
        }
        return entityList;
    }

    @Override
    public boolean grantMilestoneReward(Long activityId, Long milestoneId, String userId, String drawOrderId, String rewardDesc, String couponId, Integer grantedPoints) {
        return marketingDao.insertLotteryUserMilestone(LotteryUserMilestone.builder()
                .activityId(activityId)
                .milestoneId(milestoneId)
                .userId(userId)
                .drawOrderId(drawOrderId)
                .rewardDesc(rewardDesc)
                .grantedCouponId(couponId)
                .grantedPoints(grantedPoints)
                .build()) == 1;
    }

    @Override
    public void createDrawOrder(String drawOrderId, Long activityId, String userId, String source, String channel, Integer costPoints) {
        marketingDao.insertLotteryDrawOrder(LotteryDrawOrder.builder()
                .drawOrderId(drawOrderId)
                .activityId(activityId)
                .userId(userId)
                .source(source)
                .channel(channel)
                .costPoints(costPoints)
                .drawCount(0)
                .grantedPoints(0)
                .status("INIT")
                .build());
    }

    @Override
    public void completeDrawOrder(String drawOrderId, Integer drawCount, Long awardId, String awardDesc, Integer grantedPoints, String grantedCouponId, String status) {
        marketingDao.updateLotteryDrawOrder(drawOrderId, drawCount, awardId, awardDesc, grantedPoints, grantedCouponId, status);
    }

    @Override
    public boolean isUserBlocked(String userId, String blockType) {
        UserBlacklist userBlacklist = marketingDao.queryUserBlacklist(userId, blockType);
        return userBlacklist != null && Integer.valueOf(1).equals(userBlacklist.getStatus());
    }

    private Date[] buildValidTimeRange(CouponTemplate couponTemplate) {
        if ("FIXED".equalsIgnoreCase(couponTemplate.getValidType())) {
            return new Date[]{couponTemplate.getValidStartTime(), couponTemplate.getValidEndTime()};
        }
        Date startTime = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(startTime);
        calendar.add(Calendar.DAY_OF_YEAR, couponTemplate.getValidDays() == null ? 15 : couponTemplate.getValidDays());
        return new Date[]{startTime, calendar.getTime()};
    }

    private PointAccountEntity toPointAccountEntity(PointAccount pointAccount) {
        if (pointAccount == null) {
            return null;
        }
        return PointAccountEntity.builder()
                .userId(pointAccount.getUserId())
                .totalEarnedPoints(pointAccount.getTotalEarnedPoints())
                .totalConsumePoints(pointAccount.getTotalConsumePoints())
                .availablePoints(pointAccount.getAvailablePoints())
                .frozenPoints(pointAccount.getFrozenPoints())
                .build();
    }

    private LotteryActivityEntity toLotteryActivityEntity(LotteryActivity lotteryActivity) {
        if (lotteryActivity == null) {
            return null;
        }
        return LotteryActivityEntity.builder()
                .id(lotteryActivity.getId())
                .activityName(lotteryActivity.getActivityName())
                .drawCostPoints(lotteryActivity.getDrawCostPoints())
                .status(lotteryActivity.getStatus())
                .startTime(lotteryActivity.getStartTime())
                .endTime(lotteryActivity.getEndTime())
                .remark(lotteryActivity.getRemark())
                .build();
    }

    private LotteryAwardEntity toLotteryAwardEntity(LotteryAward lotteryAward) {
        if (lotteryAward == null) {
            return null;
        }
        return LotteryAwardEntity.builder()
                .id(lotteryAward.getId())
                .activityId(lotteryAward.getActivityId())
                .awardName(lotteryAward.getAwardName())
                .awardDesc(lotteryAward.getAwardDesc())
                .awardType(lotteryAward.getAwardType())
                .awardValue(lotteryAward.getAwardValue())
                .couponTemplateId(lotteryAward.getCouponTemplateId())
                .probabilityWeight(lotteryAward.getProbabilityWeight())
                .stockTotal(lotteryAward.getStockTotal())
                .stockUsed(lotteryAward.getStockUsed())
                .fallbackAwardId(lotteryAward.getFallbackAwardId())
                .build();
    }

    private CouponTemplateEntity toCouponTemplateEntity(CouponTemplate couponTemplate) {
        if (couponTemplate == null) {
            return null;
        }
        return CouponTemplateEntity.builder()
                .id(couponTemplate.getId())
                .templateCode(couponTemplate.getTemplateCode())
                .couponName(couponTemplate.getCouponName())
                .couponType(couponTemplate.getCouponType())
                .discountRate(couponTemplate.getDiscountRate())
                .thresholdAmount(couponTemplate.getThresholdAmount())
                .reduceAmount(couponTemplate.getReduceAmount())
                .minPayAmount(couponTemplate.getMinPayAmount())
                .goodsAmountMax(couponTemplate.getGoodsAmountMax())
                .applicableGoodsIds(couponTemplate.getApplicableGoodsIds())
                .stockTotal(couponTemplate.getStockTotal())
                .issuedCount(couponTemplate.getIssuedCount())
                .validType(couponTemplate.getValidType())
                .validDays(couponTemplate.getValidDays())
                .validStartTime(couponTemplate.getValidStartTime())
                .validEndTime(couponTemplate.getValidEndTime())
                .build();
    }

    private LotteryMilestoneEntity toLotteryMilestoneEntity(LotteryMilestone lotteryMilestone) {
        if (lotteryMilestone == null) {
            return null;
        }
        return LotteryMilestoneEntity.builder()
                .id(lotteryMilestone.getId())
                .activityId(lotteryMilestone.getActivityId())
                .milestoneCount(lotteryMilestone.getMilestoneCount())
                .rewardType(lotteryMilestone.getRewardType())
                .couponTemplateId(lotteryMilestone.getCouponTemplateId())
                .pointValue(lotteryMilestone.getPointValue())
                .rewardDesc(lotteryMilestone.getRewardDesc())
                .build();
    }

    private UserCouponEntity toUserCouponEntity(UserCoupon userCoupon) {
        if (userCoupon == null) {
            return null;
        }
        return UserCouponEntity.builder()
                .couponId(userCoupon.getCouponId())
                .templateId(userCoupon.getTemplateId())
                .userId(userCoupon.getUserId())
                .couponName(userCoupon.getCouponName())
                .couponType(userCoupon.getCouponType())
                .discountRate(userCoupon.getDiscountRate())
                .thresholdAmount(userCoupon.getThresholdAmount())
                .reduceAmount(userCoupon.getReduceAmount())
                .minPayAmount(userCoupon.getMinPayAmount())
                .goodsAmountMax(userCoupon.getGoodsAmountMax())
                .applicableGoodsIds(userCoupon.getApplicableGoodsIds())
                .status(userCoupon.getStatus())
                .validStartTime(userCoupon.getValidStartTime())
                .validEndTime(userCoupon.getValidEndTime())
                .scopeDesc(buildScopeDesc(userCoupon))
                .discountDesc(buildDiscountDesc(userCoupon))
                .build();
    }

    private String buildScopeDesc(UserCoupon userCoupon) {
        if (userCoupon.getGoodsAmountMax() != null) {
            return "限" + userCoupon.getGoodsAmountMax().setScale(0, RoundingMode.DOWN).toPlainString() + "元内商品使用";
        }
        return "全场可用";
    }

    private String buildDiscountDesc(UserCoupon userCoupon) {
        CouponTypeEnumVO couponType = CouponTypeEnumVO.valueOfCode(userCoupon.getCouponType());
        switch (couponType) {
            case PERCENTAGE:
                BigDecimal percent = userCoupon.getDiscountRate().multiply(BigDecimal.TEN).setScale(1, RoundingMode.HALF_UP);
                return percent.stripTrailingZeros().toPlainString() + "折";
            case FULL_REDUCTION:
                return "满" + userCoupon.getThresholdAmount().setScale(0, RoundingMode.DOWN).toPlainString() + "减" + userCoupon.getReduceAmount().setScale(0, RoundingMode.DOWN).toPlainString() + "元";
            case DIRECT_REDUCTION:
                return "立减" + userCoupon.getReduceAmount().setScale(0, RoundingMode.DOWN).toPlainString() + "元";
            case FREE_ORDER:
                return "最高抵扣至0.01元";
            default:
                return userCoupon.getCouponName();
        }
    }
}
