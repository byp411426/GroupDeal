package cn.byp.domain.marketing.service;

import cn.byp.domain.marketing.adapter.repository.IMarketingRepository;
import cn.byp.domain.marketing.model.entity.*;
import cn.byp.domain.marketing.model.valobj.CouponTypeEnumVO;
import cn.byp.domain.marketing.model.valobj.MarketingBlockTypeEnumVO;
import cn.byp.domain.marketing.model.valobj.AwardTypeEnumVO;
import cn.byp.domain.marketing.model.valobj.PointBillTypeEnumVO;
import cn.byp.types.common.SnowflakeIdGenerator;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class MarketingDomainService implements IMarketingDomainService {

    private static final BigDecimal MIN_PAY_AMOUNT = new BigDecimal("0.01");
    private static final int DEFAULT_LOGIN_GIFT_POINTS = 20;
    private static final int DEFAULT_CHECK_IN_POINTS = 20;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    @Resource
    private IMarketingRepository repository;

    @Override
    public void grantLoginPoints(String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        repository.initPointAccount(userId);
        String bizId = "LOGIN_GIFT:" + userId + ":" + LocalDate.now().format(DATE_FORMATTER);
        if (repository.hasPointBill(bizId)) {
            return;
        }
        boolean success = repository.addPoints(userId, DEFAULT_LOGIN_GIFT_POINTS, bizId, PointBillTypeEnumVO.LOGIN_GIFT.getCode(), "每日首次登录赠送20积分");
        if (!success) {
            log.warn("grant login points skipped userId:{} bizId:{}", userId, bizId);
        }
    }

    @Override
    public CheckInResultEntity checkIn(String userId) {
        repository.initPointAccount(userId);
        String bizId = "CHECK_IN:" + userId + ":" + LocalDate.now().format(DATE_FORMATTER);

        boolean signedToday = repository.hasPointBill(bizId);
        int gainedPoints = 0;
        if (!signedToday) {
            boolean success = repository.addPoints(userId, DEFAULT_CHECK_IN_POINTS, bizId, PointBillTypeEnumVO.CHECK_IN.getCode(), "每日签到奖励20积分");
            if (success) {
                gainedPoints = DEFAULT_CHECK_IN_POINTS;
                signedToday = true;
            }
        }

        PointAccountEntity pointAccount = repository.queryPointAccount(userId);
        return CheckInResultEntity.builder()
                .userId(userId)
                .signedToday(signedToday)
                .gainedPoints(gainedPoints)
                .availablePoints(pointAccount == null ? 0 : pointAccount.getAvailablePoints())
                .build();
    }

    @Override
    public MarketingOverviewEntity queryOverview(String userId) {
        repository.initPointAccount(userId);
        grantLoginPoints(userId);

        PointAccountEntity pointAccount = repository.queryPointAccount(userId);
        LotteryActivityEntity activity = repository.queryActiveLotteryActivity();
        List<UserCouponEntity> couponList = repository.queryAvailableUserCoupons(userId, null);
        Integer couponCount = couponList == null ? 0 : couponList.size();
        Integer totalDrawCount = activity == null ? 0 : repository.queryUserDrawCount(activity.getId(), userId);
        Integer normalizedDrawCount = totalDrawCount == null ? 0 : totalDrawCount;

        return MarketingOverviewEntity.builder()
                .userId(userId)
                .availablePoints(pointAccount == null ? 0 : pointAccount.getAvailablePoints())
                .totalEarnedPoints(pointAccount == null ? 0 : pointAccount.getTotalEarnedPoints())
                .totalConsumePoints(pointAccount == null ? 0 : pointAccount.getTotalConsumePoints())
                .drawCostPoints(activity == null ? 20 : activity.getDrawCostPoints())
                .availableCouponCount(couponCount == null ? 0 : couponCount)
                .totalDrawCount(normalizedDrawCount)
                .nextMilestoneCount(resolveNextMilestoneCount(normalizedDrawCount))
                .nextMilestoneGap(resolveNextMilestoneGap(normalizedDrawCount))
                .nextMilestoneReward(resolveNextMilestoneReward(normalizedDrawCount))
                .couponList(couponList)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LotteryDrawResultEntity drawLottery(String userId, String source, String channel) {
        repository.initPointAccount(userId);
        grantLoginPoints(userId);
        checkUserBlocked(userId);

        LotteryActivityEntity activity = repository.queryActiveLotteryActivity();
        if (activity == null) {
            throw new AppException(ResponseCode.E0201);
        }

        String drawOrderId = SnowflakeIdGenerator.getInstance().nextIdStr();
        repository.createDrawOrder(drawOrderId, activity.getId(), userId, source, channel, activity.getDrawCostPoints());

        boolean deductSuccess = repository.deductPoints(userId, activity.getDrawCostPoints(), "DRAW_CONSUME:" + drawOrderId, PointBillTypeEnumVO.DRAW_CONSUME.getCode(), "积分抽奖消耗");
        if (!deductSuccess) {
            repository.completeDrawOrder(drawOrderId, 0, null, "积分不足", 0, null, "FAIL");
            throw new AppException(ResponseCode.E0202);
        }

        Integer totalDrawCount = repository.increaseUserDrawCount(activity.getId(), userId, activity.getDrawCostPoints());
        LotteryAwardEntity award = selectAward(repository.queryLotteryAwardList(activity.getId()));
        if (award == null) {
            repository.completeDrawOrder(drawOrderId, totalDrawCount, null, "暂无可发放奖品", 0, null, "FAIL");
            throw new AppException(ResponseCode.E0203);
        }

        MarketingRewardEntity primaryReward = grantAward(userId, drawOrderId, award, false);
        List<MarketingRewardEntity> milestoneRewards = grantMilestones(activity.getId(), userId, drawOrderId, totalDrawCount);
        PointAccountEntity pointAccount = repository.queryPointAccount(userId);

        repository.completeDrawOrder(
                drawOrderId,
                totalDrawCount,
                award.getId(),
                primaryReward.getRewardDesc(),
                primaryReward.getRewardPoints() == null ? 0 : primaryReward.getRewardPoints(),
                primaryReward.getCouponId(),
                "SUCCESS");

        return LotteryDrawResultEntity.builder()
                .drawOrderId(drawOrderId)
                .costPoints(activity.getDrawCostPoints())
                .availablePoints(pointAccount == null ? 0 : pointAccount.getAvailablePoints())
                .totalDrawCount(totalDrawCount)
                .primaryReward(primaryReward)
                .milestoneRewards(milestoneRewards)
                .build();
    }

    @Override
    public CouponSettlementEntity evaluateCoupon(String userId, String couponId, String goodsId, BigDecimal amount, String source, String channel) {
        if (couponId == null || couponId.isBlank()) {
            return null;
        }

        if (repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.ALL.getCode())
                || repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.COUPON.getCode())) {
            throw new AppException(ResponseCode.E0204);
        }

        UserCouponEntity userCoupon = repository.queryUserCoupon(userId, couponId);
        if (userCoupon == null) {
            throw new AppException(ResponseCode.E0207);
        }

        BigDecimal baseAmount = amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
        if (baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ResponseCode.E0207);
        }

        validateCouponScope(userCoupon, goodsId, baseAmount);

        BigDecimal couponDiscountPrice = calculateCouponDiscount(userCoupon, baseAmount);
        BigDecimal payPrice = baseAmount.subtract(couponDiscountPrice).max(resolveMinPayAmount(userCoupon)).setScale(2, RoundingMode.HALF_UP);
        couponDiscountPrice = baseAmount.subtract(payPrice).setScale(2, RoundingMode.HALF_UP);

        if (couponDiscountPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException(ResponseCode.E0207);
        }

        return CouponSettlementEntity.builder()
                .couponId(userCoupon.getCouponId())
                .couponName(userCoupon.getCouponName())
                .couponType(userCoupon.getCouponType())
                .couponDiscountPrice(couponDiscountPrice)
                .payPrice(payPrice)
                .ruleDesc(userCoupon.getScopeDesc())
                .build();
    }

    @Override
    public AvailableCouponsEntity queryAvailableCoupons(String userId, String goodsId, BigDecimal amount, String source, String channel) {
        repository.initPointAccount(userId);
        BigDecimal baseAmount = amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
        List<UserCouponEntity> couponList = repository.queryAvailableUserCoupons(userId, null);
        List<AvailableCouponItemEntity> availableList = new ArrayList<>();
        List<AvailableCouponItemEntity> unavailableList = new ArrayList<>();

        boolean couponBlocked = repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.ALL.getCode())
                || repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.COUPON.getCode());

        if (couponList != null) {
            for (UserCouponEntity userCoupon : couponList) {
                AvailableCouponItemEntity.AvailableCouponItemEntityBuilder itemBuilder = AvailableCouponItemEntity.builder()
                        .couponId(userCoupon.getCouponId())
                        .couponName(userCoupon.getCouponName())
                        .couponType(userCoupon.getCouponType())
                        .discountDesc(userCoupon.getDiscountDesc())
                        .validEndTime(userCoupon.getValidEndTime())
                        .scopeDesc(userCoupon.getScopeDesc())
                        .status(userCoupon.getStatus())
                        .discountRate(userCoupon.getDiscountRate())
                        .thresholdAmount(userCoupon.getThresholdAmount())
                        .reduceAmount(userCoupon.getReduceAmount())
                        .minPayAmount(userCoupon.getMinPayAmount())
                        .goodsAmountMax(userCoupon.getGoodsAmountMax())
                        .applicableGoodsIds(userCoupon.getApplicableGoodsIds());

                if (couponBlocked) {
                    unavailableList.add(itemBuilder.applicable(false).reason("账号暂不可用优惠券").build());
                    continue;
                }
                if (baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    unavailableList.add(itemBuilder.applicable(false).reason("订单金额无效").build());
                    continue;
                }

                String reason = resolveCouponUnavailableReason(userCoupon, goodsId, baseAmount);
                if (reason != null) {
                    unavailableList.add(itemBuilder.applicable(false).reason(reason).build());
                    continue;
                }

                BigDecimal couponDiscountPrice = calculateCouponDiscount(userCoupon, baseAmount);
                BigDecimal payPrice = baseAmount.subtract(couponDiscountPrice).max(resolveMinPayAmount(userCoupon)).setScale(2, RoundingMode.HALF_UP);
                couponDiscountPrice = baseAmount.subtract(payPrice).setScale(2, RoundingMode.HALF_UP);
                if (couponDiscountPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    unavailableList.add(itemBuilder.applicable(false).reason("优惠金额无效").build());
                    continue;
                }

                availableList.add(itemBuilder
                        .applicable(true)
                        .couponDiscountPrice(couponDiscountPrice)
                        .estimatedPayPrice(payPrice)
                        .build());
            }
        }

        return AvailableCouponsEntity.builder()
                .userId(userId)
                .goodsId(goodsId)
                .amount(baseAmount)
                .availableList(availableList)
                .unavailableList(unavailableList)
                .build();
    }

    private void checkUserBlocked(String userId) {
        if (repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.ALL.getCode())
                || repository.isUserBlocked(userId, MarketingBlockTypeEnumVO.LOTTERY.getCode())) {
            throw new AppException(ResponseCode.E0204);
        }
    }

    private void validateCouponScope(UserCouponEntity userCoupon, String goodsId, BigDecimal amount) {
        String reason = resolveCouponUnavailableReason(userCoupon, goodsId, amount);
        if (reason != null) {
            throw new AppException(ResponseCode.E0207);
        }
    }

    private String resolveCouponUnavailableReason(UserCouponEntity userCoupon, String goodsId, BigDecimal amount) {
        if (!"AVAILABLE".equals(userCoupon.getStatus())) {
            return "优惠券不可用";
        }

        java.util.Date now = new java.util.Date();
        if (userCoupon.getValidStartTime() != null && userCoupon.getValidStartTime().after(now)) {
            return "优惠券尚未生效";
        }

        if (userCoupon.getValidEndTime() == null || userCoupon.getValidEndTime().before(now)) {
            return "优惠券已过期";
        }

        if (userCoupon.getGoodsAmountMax() != null && amount.compareTo(userCoupon.getGoodsAmountMax()) > 0) {
            return "超出券可用金额上限";
        }

        if (userCoupon.getThresholdAmount() != null && amount.compareTo(userCoupon.getThresholdAmount()) < 0) {
            return "未满足使用门槛";
        }

        if (userCoupon.getApplicableGoodsIds() != null && !userCoupon.getApplicableGoodsIds().isBlank()) {
            boolean matched = false;
            for (String applicableGoodsId : userCoupon.getApplicableGoodsIds().split(",")) {
                if (applicableGoodsId.trim().equals(goodsId)) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return "不适用于该商品";
            }
        }
        return null;
    }

    private BigDecimal calculateCouponDiscount(UserCouponEntity userCoupon, BigDecimal amount) {
        CouponTypeEnumVO couponType = CouponTypeEnumVO.valueOfCode(userCoupon.getCouponType());
        BigDecimal minPayAmount = resolveMinPayAmount(userCoupon);
        BigDecimal rawDiscount;
        switch (couponType) {
            case PERCENTAGE -> {
                BigDecimal rate = userCoupon.getDiscountRate() == null ? BigDecimal.ONE : userCoupon.getDiscountRate();
                BigDecimal discountedAmount = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
                rawDiscount = amount.subtract(discountedAmount);
            }
            case FULL_REDUCTION, DIRECT_REDUCTION -> rawDiscount = userCoupon.getReduceAmount() == null ? BigDecimal.ZERO : userCoupon.getReduceAmount();
            case FREE_ORDER -> rawDiscount = amount.subtract(minPayAmount);
            default -> rawDiscount = BigDecimal.ZERO;
        }

        BigDecimal maxDiscount = amount.subtract(minPayAmount);
        if (maxDiscount.compareTo(BigDecimal.ZERO) < 0) {
            maxDiscount = BigDecimal.ZERO;
        }
        return rawDiscount.min(maxDiscount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveMinPayAmount(UserCouponEntity userCoupon) {
        return userCoupon.getMinPayAmount() == null ? MIN_PAY_AMOUNT : userCoupon.getMinPayAmount();
    }

    private LotteryAwardEntity selectAward(List<LotteryAwardEntity> awardList) {
        if (awardList == null || awardList.isEmpty()) {
            return null;
        }

        List<LotteryAwardEntity> candidateList = new ArrayList<>(awardList);
        while (!candidateList.isEmpty()) {
            LotteryAwardEntity selected = pickByWeight(candidateList);
            if (selected == null) {
                return null;
            }
            boolean reserved = repository.reserveAwardStock(selected.getId());
            if (reserved) {
                return selected;
            }
            candidateList.removeIf(item -> item.getId().equals(selected.getId()));
        }
        return null;
    }

    private LotteryAwardEntity pickByWeight(List<LotteryAwardEntity> awardList) {
        int totalWeight = awardList.stream()
                .map(LotteryAwardEntity::getProbabilityWeight)
                .filter(weight -> weight != null && weight > 0)
                .reduce(0, Integer::sum);
        if (totalWeight <= 0) {
            return awardList.stream().max(Comparator.comparing(LotteryAwardEntity::getId)).orElse(null);
        }
        int randomWeight = ThreadLocalRandom.current().nextInt(totalWeight);
        int current = 0;
        for (LotteryAwardEntity award : awardList) {
            current += award.getProbabilityWeight();
            if (randomWeight < current) {
                return award;
            }
        }
        return awardList.get(awardList.size() - 1);
    }

    private MarketingRewardEntity grantAward(String userId, String drawOrderId, LotteryAwardEntity award, boolean milestoneReward) {
        AwardTypeEnumVO awardType = AwardTypeEnumVO.valueOfCode(award.getAwardType());
        switch (awardType) {
            case POINT:
                String pointBizId = (milestoneReward ? "MILESTONE_AWARD:" : "DRAW_AWARD:") + drawOrderId + ":" + award.getId();
                repository.addPoints(userId, award.getAwardValue(), pointBizId, PointBillTypeEnumVO.DRAW_AWARD.getCode(), award.getAwardDesc());
                return MarketingRewardEntity.builder()
                        .rewardType(awardType.getCode())
                        .rewardName(award.getAwardName())
                        .rewardDesc(award.getAwardDesc())
                        .rewardPoints(award.getAwardValue())
                        .build();
            case COUPON:
                String grantBizId = (milestoneReward ? "MILESTONE_COUPON:" : "DRAW_COUPON:") + drawOrderId + ":" + award.getId();
                String couponId = repository.issueCoupon(userId, award.getCouponTemplateId(), milestoneReward ? "LOTTERY_MILESTONE" : "LOTTERY_DRAW", grantBizId);
                return MarketingRewardEntity.builder()
                        .rewardType(awardType.getCode())
                        .rewardName(award.getAwardName())
                        .rewardDesc(award.getAwardDesc())
                        .couponId(couponId)
                        .build();
            default:
                throw new AppException(ResponseCode.UN_ERROR);
        }
    }

    private List<MarketingRewardEntity> grantMilestones(Long activityId, String userId, String drawOrderId, Integer totalDrawCount) {
        List<LotteryMilestoneEntity> milestoneList = repository.queryReachableUnclaimedMilestones(activityId, userId, totalDrawCount);
        List<MarketingRewardEntity> rewardList = new ArrayList<>();
        for (LotteryMilestoneEntity milestone : milestoneList) {
            MarketingRewardEntity rewardEntity;
            if (AwardTypeEnumVO.POINT.getCode().equals(milestone.getRewardType())) {
                LotteryAwardEntity awardEntity = LotteryAwardEntity.builder()
                        .id(milestone.getId())
                        .awardName(milestone.getRewardDesc())
                        .awardDesc(milestone.getRewardDesc())
                        .awardType(milestone.getRewardType())
                        .awardValue(milestone.getPointValue())
                        .build();
                rewardEntity = grantAward(userId, drawOrderId, awardEntity, true);
            } else {
                CouponTemplateEntity templateEntity = repository.queryCouponTemplate(milestone.getCouponTemplateId());
                LotteryAwardEntity awardEntity = LotteryAwardEntity.builder()
                        .id(milestone.getId())
                        .awardName(templateEntity.getCouponName())
                        .awardDesc(milestone.getRewardDesc())
                        .awardType(milestone.getRewardType())
                        .couponTemplateId(milestone.getCouponTemplateId())
                        .build();
                rewardEntity = grantAward(userId, drawOrderId, awardEntity, true);
            }
            boolean milestoneGranted = repository.grantMilestoneReward(activityId, milestone.getId(), userId, drawOrderId, milestone.getRewardDesc(), rewardEntity.getCouponId(), rewardEntity.getRewardPoints() == null ? 0 : rewardEntity.getRewardPoints());
            if (milestoneGranted) {
                rewardList.add(rewardEntity);
            }
        }
        return rewardList;
    }

    private Integer resolveNextMilestoneCount(Integer totalDrawCount) {
        for (int milestone : new int[]{5, 10, 20, 30, 50, 66}) {
            if (totalDrawCount < milestone) {
                return milestone;
            }
        }
        return 66;
    }

    private Integer resolveNextMilestoneGap(Integer totalDrawCount) {
        Integer nextCount = resolveNextMilestoneCount(totalDrawCount);
        return Math.max(nextCount - totalDrawCount, 0);
    }

    private String resolveNextMilestoneReward(Integer totalDrawCount) {
        if (totalDrawCount < 5) {
            return "满50减5元券";
        }
        if (totalDrawCount < 10) {
            return "满100减10元券";
        }
        if (totalDrawCount < 20) {
            return "全场8折券";
        }
        if (totalDrawCount < 30) {
            return "立减20元券";
        }
        if (totalDrawCount < 50) {
            return "100元内5折券";
        }
        return "100元内免单券";
    }
}
