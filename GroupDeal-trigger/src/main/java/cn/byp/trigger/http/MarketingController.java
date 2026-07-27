package cn.byp.trigger.http;

import cn.byp.api.IMarketingService;
import cn.byp.api.dto.*;
import cn.byp.api.response.Response;
import cn.byp.domain.marketing.model.entity.AvailableCouponItemEntity;
import cn.byp.domain.marketing.model.entity.AvailableCouponsEntity;
import cn.byp.domain.marketing.model.entity.LotteryDrawResultEntity;
import cn.byp.domain.marketing.model.entity.MarketingOverviewEntity;
import cn.byp.domain.marketing.model.entity.MarketingRewardEntity;
import cn.byp.domain.marketing.model.entity.CheckInResultEntity;
import cn.byp.domain.marketing.model.entity.UserCouponEntity;
import cn.byp.domain.marketing.service.IMarketingDomainService;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/marketing/")
public class MarketingController implements IMarketingService {

    @Resource
    private IMarketingDomainService marketingDomainService;

    @RequestMapping(value = "query_overview", method = RequestMethod.GET)
    @Override
    public Response<MarketingOverviewResponseDTO> queryMarketingOverview(@RequestParam("userId") String userId) {
        try {
            if (StringUtils.isBlank(userId)) {
                return Response.<MarketingOverviewResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("userId 不能为空")
                        .build();
            }

            MarketingOverviewEntity overviewEntity = marketingDomainService.queryOverview(userId);
            return Response.<MarketingOverviewResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(MarketingOverviewResponseDTO.builder()
                            .userId(overviewEntity.getUserId())
                            .availablePoints(overviewEntity.getAvailablePoints())
                            .totalEarnedPoints(overviewEntity.getTotalEarnedPoints())
                            .totalConsumePoints(overviewEntity.getTotalConsumePoints())
                            .drawCostPoints(overviewEntity.getDrawCostPoints())
                            .availableCouponCount(overviewEntity.getAvailableCouponCount())
                            .totalDrawCount(overviewEntity.getTotalDrawCount())
                            .nextMilestoneCount(overviewEntity.getNextMilestoneCount())
                            .nextMilestoneGap(overviewEntity.getNextMilestoneGap())
                            .nextMilestoneReward(overviewEntity.getNextMilestoneReward())
                            .couponList(toCouponDTOList(overviewEntity.getCouponList()))
                            .build())
                    .build();
        } catch (AppException e) {
            return Response.<MarketingOverviewResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("query marketing overview error userId:{}", userId, e);
            return Response.<MarketingOverviewResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "check_in", method = RequestMethod.POST)
    @Override
    public Response<CheckInResponseDTO> checkIn(@RequestParam("userId") String userId) {
        try {
            if (StringUtils.isBlank(userId)) {
                return Response.<CheckInResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("userId 不能为空")
                        .build();
            }

            CheckInResultEntity resultEntity = marketingDomainService.checkIn(userId);
            return Response.<CheckInResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(CheckInResponseDTO.builder()
                            .userId(resultEntity.getUserId())
                            .signedToday(resultEntity.isSignedToday())
                            .gainedPoints(resultEntity.getGainedPoints())
                            .availablePoints(resultEntity.getAvailablePoints())
                            .build())
                    .build();
        } catch (AppException e) {
            return Response.<CheckInResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("check in error userId:{}", userId, e);
            return Response.<CheckInResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "query_available_coupons", method = RequestMethod.GET)
    @Override
    public Response<AvailableCouponsResponseDTO> queryAvailableCoupons(@RequestParam("userId") String userId,
                                                                       @RequestParam("goodsId") String goodsId,
                                                                       @RequestParam("amount") BigDecimal amount,
                                                                       @RequestParam(value = "source", required = false) String source,
                                                                       @RequestParam(value = "channel", required = false) String channel) {
        try {
            if (StringUtils.isBlank(userId) || StringUtils.isBlank(goodsId) || amount == null) {
                return Response.<AvailableCouponsResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("userId、goodsId、amount 不能为空")
                        .build();
            }

            AvailableCouponsEntity couponsEntity = marketingDomainService.queryAvailableCoupons(userId, goodsId, amount, source, channel);
            return Response.<AvailableCouponsResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AvailableCouponsResponseDTO.builder()
                            .userId(couponsEntity.getUserId())
                            .goodsId(couponsEntity.getGoodsId())
                            .amount(couponsEntity.getAmount())
                            .availableList(toAvailableCouponItemDTOList(couponsEntity.getAvailableList()))
                            .unavailableList(toAvailableCouponItemDTOList(couponsEntity.getUnavailableList()))
                            .build())
                    .build();
        } catch (AppException e) {
            return Response.<AvailableCouponsResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("query available coupons error userId:{} goodsId:{}", userId, goodsId, e);
            return Response.<AvailableCouponsResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "draw_lottery", method = RequestMethod.POST)
    @Override
    public Response<DrawLotteryResponseDTO> drawLottery(@RequestBody DrawLotteryRequestDTO requestDTO) {
        try {
            if (requestDTO == null || StringUtils.isBlank(requestDTO.getUserId())) {
                return Response.<DrawLotteryResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("userId 不能为空")
                        .build();
            }

            LotteryDrawResultEntity drawResultEntity = marketingDomainService.drawLottery(requestDTO.getUserId(), requestDTO.getSource(), requestDTO.getChannel());
            return Response.<DrawLotteryResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(DrawLotteryResponseDTO.builder()
                            .drawOrderId(drawResultEntity.getDrawOrderId())
                            .costPoints(drawResultEntity.getCostPoints())
                            .availablePoints(drawResultEntity.getAvailablePoints())
                            .totalDrawCount(drawResultEntity.getTotalDrawCount())
                            .primaryReward(toRewardDTO(drawResultEntity.getPrimaryReward()))
                            .milestoneRewards(toRewardDTOList(drawResultEntity.getMilestoneRewards()))
                            .build())
                    .build();
        } catch (AppException e) {
            return Response.<DrawLotteryResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("draw lottery error userId:{}", requestDTO == null ? null : requestDTO.getUserId(), e);
            return Response.<DrawLotteryResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    private List<MarketingCouponDTO> toCouponDTOList(List<UserCouponEntity> couponEntityList) {
        List<MarketingCouponDTO> couponDTOList = new ArrayList<>();
        if (couponEntityList == null) {
            return couponDTOList;
        }
        for (UserCouponEntity couponEntity : couponEntityList) {
            couponDTOList.add(MarketingCouponDTO.builder()
                    .couponId(couponEntity.getCouponId())
                    .couponName(couponEntity.getCouponName())
                    .couponType(couponEntity.getCouponType())
                    .discountDesc(couponEntity.getDiscountDesc())
                    .validEndTime(couponEntity.getValidEndTime())
                    .scopeDesc(couponEntity.getScopeDesc())
                    .status(couponEntity.getStatus())
                    .discountRate(couponEntity.getDiscountRate())
                    .thresholdAmount(couponEntity.getThresholdAmount())
                    .reduceAmount(couponEntity.getReduceAmount())
                    .minPayAmount(couponEntity.getMinPayAmount())
                    .goodsAmountMax(couponEntity.getGoodsAmountMax())
                    .applicableGoodsIds(couponEntity.getApplicableGoodsIds())
                    .build());
        }
        return couponDTOList;
    }

    private List<AvailableCouponItemDTO> toAvailableCouponItemDTOList(List<AvailableCouponItemEntity> itemEntityList) {
        List<AvailableCouponItemDTO> itemDTOList = new ArrayList<>();
        if (itemEntityList == null) {
            return itemDTOList;
        }
        for (AvailableCouponItemEntity itemEntity : itemEntityList) {
            itemDTOList.add(AvailableCouponItemDTO.builder()
                    .couponId(itemEntity.getCouponId())
                    .couponName(itemEntity.getCouponName())
                    .couponType(itemEntity.getCouponType())
                    .discountDesc(itemEntity.getDiscountDesc())
                    .validEndTime(itemEntity.getValidEndTime())
                    .scopeDesc(itemEntity.getScopeDesc())
                    .status(itemEntity.getStatus())
                    .discountRate(itemEntity.getDiscountRate())
                    .thresholdAmount(itemEntity.getThresholdAmount())
                    .reduceAmount(itemEntity.getReduceAmount())
                    .minPayAmount(itemEntity.getMinPayAmount())
                    .goodsAmountMax(itemEntity.getGoodsAmountMax())
                    .applicableGoodsIds(itemEntity.getApplicableGoodsIds())
                    .applicable(itemEntity.isApplicable())
                    .reason(itemEntity.getReason())
                    .couponDiscountPrice(itemEntity.getCouponDiscountPrice())
                    .estimatedPayPrice(itemEntity.getEstimatedPayPrice())
                    .build());
        }
        return itemDTOList;
    }

    private MarketingRewardDTO toRewardDTO(MarketingRewardEntity rewardEntity) {
        if (rewardEntity == null) {
            return null;
        }
        return MarketingRewardDTO.builder()
                .rewardType(rewardEntity.getRewardType())
                .rewardName(rewardEntity.getRewardName())
                .rewardDesc(rewardEntity.getRewardDesc())
                .rewardPoints(rewardEntity.getRewardPoints())
                .couponId(rewardEntity.getCouponId())
                .build();
    }

    private List<MarketingRewardDTO> toRewardDTOList(List<MarketingRewardEntity> rewardEntityList) {
        List<MarketingRewardDTO> rewardDTOList = new ArrayList<>();
        if (rewardEntityList == null) {
            return rewardDTOList;
        }
        for (MarketingRewardEntity rewardEntity : rewardEntityList) {
            rewardDTOList.add(toRewardDTO(rewardEntity));
        }
        return rewardDTOList;
    }
}
