package cn.byp.trigger.http;

import cn.byp.api.IMarketTradeService;
import cn.byp.api.dto.*;
import cn.byp.api.response.Response;
import cn.byp.domain.activity.model.entity.MarketProductEntity;
import cn.byp.domain.activity.model.entity.TrialBalanceEntity;
import cn.byp.domain.marketing.model.entity.CouponSettlementEntity;
import cn.byp.domain.marketing.service.IMarketingDomainService;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.service.IIndexGroupBuyMarketService;
import cn.byp.domain.trade.adapter.repository.IRefundOrderRepository;
import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.entity.*;
import cn.byp.domain.trade.model.valobj.RefundMessageStatusEnumVO;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;
import cn.byp.domain.trade.service.ITradeLockOrderService;
import cn.byp.domain.trade.service.ITradeSettlementOrderService;
import cn.byp.trigger.kafka.UserBehaviorEventPublisher;
import cn.byp.trigger.service.IRefundOrderApplicationService;
import cn.byp.types.enums.ResponseCode;
import cn.byp.types.enums.UserBehaviorTypeEnum;
import cn.byp.types.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.Date;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 营销交易服务
 * @create 2025-01-11 14:01
 */
@Slf4j
@RestController()
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/trade/")
public class MarketTradeController implements IMarketTradeService {

    private static final long PAY_TIMEOUT_MILLIS = 30L * 60L * 1000L;

    //活动试算的服务
    @Resource
    private IIndexGroupBuyMarketService indexGroupBuyMarketService;

    @Resource
    private ITradeLockOrderService tradeOrderService;

    @Resource
    private ITradeSettlementOrderService tradeSettlementOrderService;

    @Resource
    private ITradeRepository tradeRepository;
    @Resource
    private IRefundOrderRepository refundOrderRepository;

    @Resource
    private IMarketingDomainService marketingDomainService;
    @Resource
    private IRefundOrderApplicationService refundOrderApplicationService;

    @Resource
    private UserBehaviorEventPublisher userBehaviorEventPublisher;

    @RequestMapping(value = "lock_market_pay_order", method = RequestMethod.POST)
    @Override
    public Response<LockMarketPayOrderResponseDTO> lockMarketPayOrder(@RequestBody LockMarketPayOrderRequestDTO lockMarketPayOrderRequestDTO) {
        try {
            // 参数
            String userId = lockMarketPayOrderRequestDTO.getUserId();
            String source = lockMarketPayOrderRequestDTO.getSource();
            String channel = lockMarketPayOrderRequestDTO.getChannel();
            String goodsId = lockMarketPayOrderRequestDTO.getGoodsId();
            Long activityId = lockMarketPayOrderRequestDTO.getActivityId();
            String outTradeNo = lockMarketPayOrderRequestDTO.getOutTradeNo();
            String teamId = lockMarketPayOrderRequestDTO.getTeamId();
            String notifyUrl = lockMarketPayOrderRequestDTO.getNotifyUrl();
            String couponId = lockMarketPayOrderRequestDTO.getCouponId();

            log.info("营销交易锁单:{} LockMarketPayOrderRequestDTO:{}", userId, JSON.toJSONString(lockMarketPayOrderRequestDTO));

            if (StringUtils.isBlank(userId) || StringUtils.isBlank(source) || StringUtils.isBlank(channel) || StringUtils.isBlank(goodsId) || StringUtils.isBlank(goodsId) || null == activityId) {
                return Response.<LockMarketPayOrderResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            // 查询 outTradeNo 是否已经存在交易记录
            MarketPayOrderEntity marketPayOrderEntity = tradeOrderService.queryNoPayMarketPayOrderByOutTradeNo(userId, outTradeNo);
            if (null != marketPayOrderEntity) {
                LockMarketPayOrderResponseDTO lockMarketPayOrderResponseDTO = LockMarketPayOrderResponseDTO.builder()
                        .orderId(marketPayOrderEntity.getOrderId())
                        .teamId(marketPayOrderEntity.getTeamId())
                        .originalPrice(marketPayOrderEntity.getOriginalPrice())
                        .deductionPrice(marketPayOrderEntity.getDeductionPrice())
                        .couponDiscountPrice(marketPayOrderEntity.getCouponDiscountPrice())
                        .payPrice(marketPayOrderEntity.getPayPrice())
                        .couponId(marketPayOrderEntity.getCouponId())
                        .couponName(marketPayOrderEntity.getCouponName())
                        .couponType(marketPayOrderEntity.getCouponType())
                        .tradeOrderStatus(marketPayOrderEntity.getTradeOrderStatusEnumVO().getCode())
                        .build();

                log.info("交易锁单记录(存在):{} marketPayOrderEntity:{}", userId, JSON.toJSONString(marketPayOrderEntity));
                return Response.<LockMarketPayOrderResponseDTO>builder()
                        .code(ResponseCode.SUCCESS.getCode())
                        .info(ResponseCode.SUCCESS.getInfo())
                        .data(lockMarketPayOrderResponseDTO)
                        .build();
            }

            // 判断拼团锁单是否完成了目标，并读取该团锁价。
            GroupBuyProgressVO groupBuyProgressVO = null;
            if (null != teamId) {
                groupBuyProgressVO = tradeOrderService.queryGroupBuyProgress(teamId);
                if (null != groupBuyProgressVO && Objects.equals(groupBuyProgressVO.getTargetCount(), groupBuyProgressVO.getLockCount())) {
                    log.info("交易锁单拦截-拼单目标已达成:{} {}", userId, teamId);
                    return Response.<LockMarketPayOrderResponseDTO>builder()
                            .code(ResponseCode.E0006.getCode())
                            .info(ResponseCode.E0006.getInfo())
                            .build();
                }
            }

            // 营销优惠试算
            TrialBalanceEntity trialBalanceEntity = indexGroupBuyMarketService.indexMarketTrial(MarketProductEntity.builder()
                    .userId(userId)
                    .source(source)
                    .channel(channel)
                    .goodsId(goodsId)
                    .activityId(activityId)
                    .build());

                   // 人群限定
            if (!trialBalanceEntity.getIsVisible() || !trialBalanceEntity.getIsEnable()){
                return Response.<LockMarketPayOrderResponseDTO>builder()
                        .code(ResponseCode.E0007.getCode())
                        .info(ResponseCode.E0007.getInfo())
                        .build();
            }
            GroupBuyActivityDiscountVO groupBuyActivityDiscountVO = trialBalanceEntity.getGroupBuyActivityDiscountVO();
            java.math.BigDecimal effectiveOriginalPrice = null != groupBuyProgressVO && null != groupBuyProgressVO.getOriginalPrice()
                    ? groupBuyProgressVO.getOriginalPrice() : trialBalanceEntity.getOriginalPrice();
            java.math.BigDecimal effectivePayPrice = null != groupBuyProgressVO && null != groupBuyProgressVO.getPayPrice()
                    ? groupBuyProgressVO.getPayPrice() : trialBalanceEntity.getPayPrice();
            java.math.BigDecimal effectiveDeductionPrice = effectiveOriginalPrice.subtract(effectivePayPrice);
            CouponSettlementEntity couponSettlementEntity = null;
            if (StringUtils.isNotBlank(couponId)) {
                couponSettlementEntity = marketingDomainService.evaluateCoupon(userId, couponId, goodsId, effectivePayPrice, source, channel);
            }

            // 锁单
            marketPayOrderEntity = tradeOrderService.lockMarketPayOrder(
                    UserEntity.builder().userId(userId).build(),
                    PayActivityEntity.builder()
                            .teamId(teamId)
                            .activityId(activityId)
                            .activityName(groupBuyActivityDiscountVO.getActivityName())
                            .startTime(groupBuyActivityDiscountVO.getStartTime())
                            .endTime(groupBuyActivityDiscountVO.getEndTime())
                            .targetCount(groupBuyActivityDiscountVO.getTarget())
                            .validTime(groupBuyActivityDiscountVO.getValidTime())
                            .build(),
                    PayDiscountEntity.builder()
                            .source(source)
                            .channel(channel)
                            .goodsId(goodsId)
                            .goodsName(trialBalanceEntity.getGoodsName())
                            .originalPrice(effectiveOriginalPrice)
                            .deductionPrice(effectiveDeductionPrice)
                            .couponId(couponSettlementEntity == null ? null : couponSettlementEntity.getCouponId())
                            .couponName(couponSettlementEntity == null ? null : couponSettlementEntity.getCouponName())
                            .couponType(couponSettlementEntity == null ? null : couponSettlementEntity.getCouponType())
                            .couponDiscountPrice(couponSettlementEntity == null ? null : couponSettlementEntity.getCouponDiscountPrice())
                            .payPrice(couponSettlementEntity == null ? effectivePayPrice : couponSettlementEntity.getPayPrice())
                            .outTradeNo(outTradeNo)
                            .notifyUrl(notifyUrl)
                            .build());

            log.info("交易锁单记录(新):{} marketPayOrderEntity:{}", userId, JSON.toJSONString(marketPayOrderEntity));

            userBehaviorEventPublisher.publishIdempotent("LOCK:" + outTradeNo, userId,
                    UserBehaviorTypeEnum.LOCK.getCode(), lockMarketPayOrderRequestDTO.getGoodsId(),
                    lockMarketPayOrderRequestDTO.getActivityId(), null, source, channel);

            // 返回结果
            return Response.<LockMarketPayOrderResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(LockMarketPayOrderResponseDTO.builder()
                            .orderId(marketPayOrderEntity.getOrderId())
                            .teamId(marketPayOrderEntity.getTeamId())
                            .originalPrice(marketPayOrderEntity.getOriginalPrice())
                            .deductionPrice(marketPayOrderEntity.getDeductionPrice())
                            .couponDiscountPrice(marketPayOrderEntity.getCouponDiscountPrice())
                            .payPrice(marketPayOrderEntity.getPayPrice())
                            .couponId(marketPayOrderEntity.getCouponId())
                            .couponName(marketPayOrderEntity.getCouponName())
                            .couponType(marketPayOrderEntity.getCouponType())
                            .tradeOrderStatus(marketPayOrderEntity.getTradeOrderStatusEnumVO().getCode())
                            .build())
                    .build();
        } catch (AppException e) {
            log.error("营销交易锁单业务异常:{} LockMarketPayOrderRequestDTO:{}", lockMarketPayOrderRequestDTO.getUserId(), JSON.toJSONString(lockMarketPayOrderRequestDTO), e);
            return Response.<LockMarketPayOrderResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("营销交易锁单服务失败:{} LockMarketPayOrderRequestDTO:{}", lockMarketPayOrderRequestDTO.getUserId(), JSON.toJSONString(lockMarketPayOrderRequestDTO), e);
            return Response.<LockMarketPayOrderResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }
    @RequestMapping(value = "settlement_market_pay_order", method = RequestMethod.POST)
    @Override
    public Response<SettlementMarketPayOrderResponseDTO> settlementMarketPayOrder(@RequestBody SettlementMarketPayOrderRequestDTO requestDTO) {
        try{
            log.info("营销交易组队结算开始:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO));

            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getSource()) || StringUtils.isBlank(requestDTO.getChannel()) || StringUtils.isBlank(requestDTO.getOutTradeNo()) || null == requestDTO.getOutTradeTime()) {
                log.warn("营销交易组队结算参数校验失败:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO));
                return Response.<SettlementMarketPayOrderResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            // 1. 结算服务
            TradePaySettlementEntity tradePaySettlementEntity = tradeSettlementOrderService.settlementMarketPayOrder(TradePaySuccessEntity.builder()
                    .source(requestDTO.getSource())
                    .channel(requestDTO.getChannel())
                    .userId(requestDTO.getUserId())
                    .outTradeNo(requestDTO.getOutTradeNo())
                    .outTradeTime(requestDTO.getOutTradeTime())
                    .build());

            SettlementMarketPayOrderResponseDTO responseDTO = SettlementMarketPayOrderResponseDTO.builder()
                        .userId(tradePaySettlementEntity.getUserId())
                        .teamId(tradePaySettlementEntity.getTeamId())
                        .activityId(tradePaySettlementEntity.getActivityId())
                        .outTradeNo(tradePaySettlementEntity.getOutTradeNo())
                        .build();

            // 返回结果
            Response<SettlementMarketPayOrderResponseDTO> response = Response.<SettlementMarketPayOrderResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(responseDTO)
                    .build();

            log.info("营销交易组队结算完成:{} outTradeNo:{} response:{}", requestDTO.getUserId(), requestDTO.getOutTradeNo(), JSON.toJSONString(response));

            userBehaviorEventPublisher.publishIdempotent("SETTLEMENT:" + requestDTO.getOutTradeNo(),
                    requestDTO.getUserId(),
                    UserBehaviorTypeEnum.SETTLEMENT.getCode(), null,
                    tradePaySettlementEntity.getActivityId(), tradePaySettlementEntity.getTeamId(),
                    requestDTO.getSource(), requestDTO.getChannel());

            return response;
        }catch (AppException e) {
            log.error("营销交易组队结算异常:{} LockMarketPayOrderRequestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO), e);
            return Response.<SettlementMarketPayOrderResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        }catch (Exception e) {
            log.error("营销交易组队结算失败:{} LockMarketPayOrderRequestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO), e);
            return Response.<SettlementMarketPayOrderResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "cancel_order", method = RequestMethod.POST)
    @Override
    public Response<Boolean> cancelOrder(@RequestBody CancelOrderRequestDTO requestDTO) {
        try {
            log.info("取消订单开始:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO));

            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getOutTradeNo())) {
                return Response.<Boolean>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            RefundResultEntity refundOrderResultEntity = refundOrderApplicationService.refundOrder(RefundOrderRequestDTO.builder()
                    .userId(requestDTO.getUserId())
                    .outTradeNo(requestDTO.getOutTradeNo())
                    .refundReason("用户主动取消")
                    .build());
            boolean result = Boolean.TRUE.equals(refundOrderResultEntity.getAccepted());

            log.info("取消订单完成:{} outTradeNo:{} result:{}", requestDTO.getUserId(), requestDTO.getOutTradeNo(), result);

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("取消订单失败:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO), e);
            return Response.<Boolean>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "refund_order", method = RequestMethod.POST)
    @Override
    public Response<RefundOrderResponseDTO> refundOrder(@RequestBody RefundOrderRequestDTO requestDTO) {
        try {
            log.info("退单开始:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO));
            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getOutTradeNo())) {
                return Response.<RefundOrderResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            RefundResultEntity refundOrderResultEntity = refundOrderApplicationService.refundOrder(requestDTO);
            return Response.<RefundOrderResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(RefundOrderResponseDTO.builder()
                            .outTradeNo(refundOrderResultEntity.getOutTradeNo())
                            .refundScene(refundOrderResultEntity.getRefundScene().getCode())
                            .refundStatus(refundOrderResultEntity.getRefundStatus())
                            .refundStatusDesc(refundOrderResultEntity.getRefundStatusDesc())
                            .accepted(refundOrderResultEntity.getAccepted())
                            .message(refundOrderResultEntity.getMessage())
                            .success(Boolean.TRUE.equals(refundOrderResultEntity.getAccepted()))
                            .build())
                    .build();
        } catch (AppException e) {
            log.error("退单异常:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO), e);
            return Response.<RefundOrderResponseDTO>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("退单失败:{} requestDTO:{}", requestDTO.getUserId(), JSON.toJSONString(requestDTO), e);
            return Response.<RefundOrderResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "query_user_order_list", method = RequestMethod.GET)
    @Override
    public Response<List<UserOrderListResponseDTO>> queryUserOrderList(@RequestParam("userId") String userId) {
        try {
            log.info("查询用户订单列表:{}", userId);

            if (StringUtils.isBlank(userId)) {
                return Response.<List<UserOrderListResponseDTO>>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info(ResponseCode.ILLEGAL_PARAMETER.getInfo())
                        .build();
            }

            List<UserOrderEntity> orderList = tradeRepository.queryUserOrderList(userId);
            boolean hasTimeoutOrder = false;
            Date now = new Date();
            for (UserOrderEntity order : orderList) {
                if (null == order.getStatus() || order.getStatus() != 0 || null == order.getCreateTime()) {
                    continue;
                }
                Date expireTime = new Date(order.getCreateTime().getTime() + PAY_TIMEOUT_MILLIS);
                if (!now.before(expireTime)) {
                    boolean closed = tradeRepository.cancelOrder(userId, order.getOutTradeNo());
                    if (closed) {
                        hasTimeoutOrder = true;
                    }
                }
            }
            if (hasTimeoutOrder) {
                orderList = tradeRepository.queryUserOrderList(userId);
            }

            List<UserOrderListResponseDTO> result = orderList.stream().map(order -> {
                String statusDesc = buildOrderStatusDesc(order);
                RefundDisplayVO refundDisplayVO = buildRefundDisplay(order, userId);
                return UserOrderListResponseDTO.builder()
                        .orderId(order.getOrderId())
                        .teamId(order.getTeamId())
                        .activityId(order.getActivityId())
                        .goodsId(order.getGoodsId())
                        .goodsName(order.getGoodsName())
                        .originalPrice(order.getOriginalPrice())
                        .deductionPrice(order.getDeductionPrice())
                        .couponDiscountPrice(order.getCouponDiscountPrice())
                        .payPrice(order.getPayPrice())
                        .couponId(order.getCouponId())
                        .couponName(order.getCouponName())
                        .couponType(order.getCouponType())
                        .status(order.getStatus())
                        .statusDesc(statusDesc)
                        .deliveryStatus(order.getDeliveryStatus())
                        .teamStatus(order.getTeamStatus())
                        .targetCount(order.getTargetCount())
                        .completeCount(order.getCompleteCount())
                        .outTradeNo(order.getOutTradeNo())
                        .refundStatus(refundDisplayVO.refundStatus())
                        .refundStatusDesc(refundDisplayVO.refundStatusDesc())
                        .canRefund(refundDisplayVO.canRefund())
                        .refundButtonText(refundDisplayVO.refundButtonText())
                        .createTime(order.getCreateTime())
                        .build();
            }).toList();

            log.info("查询用户订单列表完成:{} count:{}", userId, result.size());

            return Response.<List<UserOrderListResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result)
                    .build();
        } catch (Exception e) {
            log.error("查询用户订单列表失败:{}", userId, e);
            return Response.<List<UserOrderListResponseDTO>>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    private String buildOrderStatusDesc(UserOrderEntity order) {
        if (null == order.getStatus()) {
            return "未知";
        }

        if (order.getStatus() == 2) {
            return null != order.getOutTradeTime() ? "已退款" : "已取消";
        }

        if (order.getStatus() == 0) {
            if (null != order.getCreateTime()) {
                Date expireTime = new Date(order.getCreateTime().getTime() + PAY_TIMEOUT_MILLIS);
                if (!new Date().before(expireTime)) {
                    return "支付超时";
                }
            }
            return "未支付";
        }

        if (null != order.getDeliveryStatus() && order.getDeliveryStatus() == 1) {
            return "已发货";
        }

        if (null != order.getTeamStatus() && order.getTeamStatus() == 0) {
            return "拼团中";
        }

        return "待发货";
    }

    private RefundDisplayVO buildRefundDisplay(UserOrderEntity order, String userId) {
        if (null == order || null == order.getStatus()) {
            return new RefundDisplayVO(null, null, Boolean.FALSE, null);
        }

        if (order.getStatus() == 2) {
            return new RefundDisplayVO("REFUNDED", null != order.getOutTradeTime() ? "退款完成" : "订单已取消", Boolean.FALSE, null);
        }

        RefundLocalMessageEntity refundLocalMessageEntity = refundOrderRepository.queryLatestRefundLocalMessage(userId, order.getOutTradeNo());
        if (null != refundLocalMessageEntity) {
            if (RefundMessageStatusEnumVO.INIT == refundLocalMessageEntity.getMessageStatus()
                    || RefundMessageStatusEnumVO.SEND_SUCCESS == refundLocalMessageEntity.getMessageStatus()) {
                return new RefundDisplayVO("REFUND_PROCESSING", "退款处理中", Boolean.FALSE, "处理中");
            }
            if (RefundMessageStatusEnumVO.SEND_FAIL == refundLocalMessageEntity.getMessageStatus()) {
                return new RefundDisplayVO("REFUND_FAIL", "退款申请失败，可重试", canRefundOrder(order), resolveRefundButtonText(order));
            }
        }

        return new RefundDisplayVO(null, null, canRefundOrder(order), resolveRefundButtonText(order));
    }

    private boolean canRefundOrder(UserOrderEntity order) {
        if (null == order || null == order.getStatus()) {
            return false;
        }
        if (order.getStatus() == 0) {
            return true;
        }
        return order.getStatus() == 1 && (null == order.getDeliveryStatus() || order.getDeliveryStatus() == 0);
    }

    private String resolveRefundButtonText(UserOrderEntity order) {
        if (!canRefundOrder(order)) {
            return null;
        }
        if (order.getStatus() == 0) {
            return "取消订单";
        }
        return "申请退款";
    }

    private record RefundDisplayVO(String refundStatus, String refundStatusDesc, Boolean canRefund, String refundButtonText) {
    }

}
