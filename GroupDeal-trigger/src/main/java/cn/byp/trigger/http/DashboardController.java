package cn.byp.trigger.http;

import cn.byp.api.IDashboardService;
import cn.byp.api.dto.DashboardAnalysisResponseDTO;
import cn.byp.api.dto.DashboardDataResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.dashboard.model.entity.DashboardDataEntity;
import cn.byp.domain.dashboard.service.DashboardService;
import cn.byp.domain.goods.adapter.repository.IGoodsRepository;
import cn.byp.infrastructure.dao.IShopDao;
import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.IDashboardAnalyticsDao;
import cn.byp.infrastructure.dao.po.DashboardBusinessMetric;
import cn.byp.infrastructure.dao.po.Shop;
import cn.byp.infrastructure.dao.po.User;
import cn.byp.trigger.service.AuthSessionService;
import cn.byp.types.enums.ResponseCode;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
/**
 * 实时数据看板接口
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/dashboard/")
public class DashboardController implements IDashboardService {

    @Resource
    private DashboardService dashboardService;

    @Resource
    private IUserDao userDao;

    @Resource
    private IGoodsRepository goodsRepository;

    @Resource
    private IShopDao shopDao;

    @Resource
    private IDashboardAnalyticsDao dashboardAnalyticsDao;

    @Resource
    private AuthSessionService authSessionService;

    @Resource
    private HttpServletRequest httpServletRequest;

    @RequestMapping(value = "query_realtime_data", method = RequestMethod.GET)
    @Override
    public Response<DashboardDataResponseDTO> queryRealtimeData(
            @RequestParam("userId") String userId,
            @RequestParam(value = "statDate", required = false) String statDate) {
        try {
            if (httpServletRequest != null
                    && !authSessionService.matches(httpServletRequest.getHeader("X-Session-Token"), userId)) {
                return denied("登录状态已失效，请重新登录");
            }
            User user = userDao.queryUserByUserId(userId);
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                return denied("用户不存在或已禁用");
            }

            String scope = null;
            String scopeName = "全平台";
            if ("MERCHANT".equals(user.getRole())) {
                Long merchantId = goodsRepository.queryMerchantIdByUserId(userId);
                Long shopId = goodsRepository.queryShopIdByUserId(userId);
                if (merchantId == null) {
                    return denied("商家账号尚未绑定商家");
                }
                if (shopId != null) {
                    scope = "shop:" + shopId;
                    Shop shop = shopDao.queryByShopId(shopId);
                    scopeName = shop == null ? "当前店铺 " + shopId : shop.getShopName();
                } else {
                    scope = "merchant:" + merchantId;
                    scopeName = "当前商家 " + merchantId;
                }
            } else if (!"ADMIN".equals(user.getRole())) {
                return denied("仅平台小二和商家可查看数据看板");
            }

            DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate, scope);
            DashboardDataResponseDTO dto = toDto(entity, scopeName);
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(dto)
                    .build();
        } catch (Exception e) {
            log.error("查询实时看板数据失败 statDate:{}", statDate, e);
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "query_analysis", method = RequestMethod.GET)
    public Response<DashboardAnalysisResponseDTO> queryAnalysis(
            @RequestParam("userId") String userId,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "merchantId", required = false) Long requestedMerchantId,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "spuId", required = false) Long spuId) {
        try {
            if (httpServletRequest == null
                    || !authSessionService.matches(httpServletRequest.getHeader("X-Session-Token"), userId)) {
                return Response.<DashboardAnalysisResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("登录状态已失效，请重新登录")
                        .build();
            }
            User user = userDao.queryUserByUserId(userId);
            if (user == null || user.getStatus() == null || user.getStatus() != 1
                    || (!"ADMIN".equals(user.getRole()) && !"MERCHANT".equals(user.getRole()))) {
                return Response.<DashboardAnalysisResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("仅平台小二和商家可查看经营分析")
                        .build();
            }

            String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String from = validDate(startDate) ? startDate : today;
            String to = validDate(endDate) ? endDate : from;
            if (from.compareTo(to) > 0) {
                String temp = from;
                from = to;
                to = temp;
            }

            Long merchantId = requestedMerchantId;
            Long shopId = null;
            if ("MERCHANT".equals(user.getRole())) {
                merchantId = goodsRepository.queryMerchantIdByUserId(userId);
                shopId = goodsRepository.queryShopIdByUserId(userId);
                if (merchantId == null) {
                    return Response.<DashboardAnalysisResponseDTO>builder()
                            .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                            .info("商家账号尚未绑定商家")
                            .build();
                }
            }

            String scope = null;
            String scopeType = "PLATFORM";
            Long scopeId = null;
            String scopeName = "全平台";
            if (spuId != null) {
                var detail = goodsRepository.queryGoodsDetail(spuId);
                if (detail == null || ("MERCHANT".equals(user.getRole())
                        && !merchantId.equals(detail.getSpu().getMerchantId()))) {
                    return Response.<DashboardAnalysisResponseDTO>builder()
                            .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                            .info("商品不存在或不属于当前商家")
                            .build();
                }
                categoryId = detail.getSpu().getCategoryId();
                scope = "spu:" + spuId;
                scopeType = "SPU";
                scopeId = spuId;
                scopeName = detail.getSpu().getGoodsName();
            } else if (categoryId != null) {
                scope = "category:" + categoryId;
                scopeType = "CATEGORY";
                scopeId = categoryId;
                Long selectedCategoryId = categoryId;
                scopeName = goodsRepository.queryAllCategories().stream()
                        .filter(c -> selectedCategoryId.equals(c.getCategoryId()))
                        .map(c -> c.getCategoryName())
                        .findFirst().orElse("品类 " + categoryId);
            } else if (shopId != null) {
                scope = "shop:" + shopId;
                scopeType = "SHOP";
                scopeId = shopId;
                Shop shop = shopDao.queryByShopId(shopId);
                scopeName = shop == null ? "店铺 " + shopId : shop.getShopName();
            } else if (merchantId != null) {
                scope = "merchant:" + merchantId;
                scopeType = "MERCHANT";
                scopeId = merchantId;
                scopeName = "商家 " + merchantId;
            }

            DashboardBusinessMetric overviewData = dashboardAnalyticsDao.queryOverview(
                    merchantId, shopId, categoryId, spuId, from, to);
            DashboardAnalysisResponseDTO.Metric overview = toMetric(overviewData, scope, to);
            String realtimeDate = to;

            List<DashboardAnalysisResponseDTO.Metric> categories = dashboardAnalyticsDao
                    .queryCategoryMetrics(merchantId, shopId, null, null, from, to)
                    .stream()
                    .map(item -> toMetric(item, "category:" + item.getCategoryId(), realtimeDate))
                    .collect(Collectors.toList());
            List<DashboardAnalysisResponseDTO.Metric> products = dashboardAnalyticsDao
                    .queryProductMetrics(merchantId, shopId, categoryId, spuId, from, to, 50)
                    .stream()
                    .map(item -> toMetric(item, "spu:" + item.getSpuId(), realtimeDate))
                    .collect(Collectors.toList());

            DashboardAnalysisResponseDTO data = DashboardAnalysisResponseDTO.builder()
                    .scopeType(scopeType)
                    .scopeId(scopeId)
                    .scopeName(scopeName)
                    .startDate(from)
                    .endDate(to)
                    .overview(overview)
                    .categories(categories)
                    .products(products)
                    .build();
            return Response.<DashboardAnalysisResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(data)
                    .build();
        } catch (Exception e) {
            log.error("查询多维经营看板失败 userId:{}", userId, e);
            return Response.<DashboardAnalysisResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info("经营数据查询失败")
                    .build();
        }
    }

    private DashboardAnalysisResponseDTO.Metric toMetric(DashboardBusinessMetric source,
                                                           String realtimeScope,
                                                           String statDate) {
        DashboardBusinessMetric metric = source == null ? new DashboardBusinessMetric() : source;
        DashboardDataEntity realtime = dashboardService.queryRealtimeData(statDate, realtimeScope);
        long locks = value(metric.getLockOrders());
        long paid = value(metric.getPaidOrders());
        long success = value(metric.getTeamSuccessOrders());
        return DashboardAnalysisResponseDTO.Metric.builder()
                .dimensionId(metric.getDimensionId())
                .dimensionName(metric.getDimensionName())
                .merchantId(metric.getMerchantId())
                .shopId(metric.getShopId())
                .categoryId(metric.getCategoryId())
                .spuId(metric.getSpuId())
                .viewPv(realtime.getViewPv())
                .viewUv(realtime.getViewUv())
                .lockPv(realtime.getLockPv())
                .lockUv(realtime.getLockUv())
                .lockOrders(locks)
                .paidOrders(paid)
                .paidUsers(value(metric.getPaidUsers()))
                .teamSuccessOrders(success)
                .deliveredOrders(value(metric.getDeliveredOrders()))
                .gmv(metric.getGmv() == null ? BigDecimal.ZERO : metric.getGmv())
                .payConversionRate(rate(paid, locks))
                .teamSuccessRate(rate(success, paid))
                .build();
    }

    private long value(Long value) {
        return value == null ? 0L : value;
    }

    private double rate(long numerator, long denominator) {
        if (denominator <= 0) return 0D;
        return BigDecimal.valueOf(numerator * 100D / denominator)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private boolean validDate(String value) {
        if (value == null || !value.matches("\\d{8}")) return false;
        try {
            LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 保留给域内单元测试和旧 Java 调用方的全平台查询；HTTP 入口只暴露带 userId 的方法。
     */
    public Response<DashboardDataResponseDTO> queryRealtimeData(String statDate) {
        try {
            DashboardDataEntity entity = dashboardService.queryRealtimeData(statDate);
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toDto(entity, "全平台"))
                    .build();
        } catch (Exception e) {
            log.error("查询实时看板数据失败 statDate:{}", statDate, e);
            return Response.<DashboardDataResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    private DashboardDataResponseDTO toDto(DashboardDataEntity entity, String scopeName) {
        return DashboardDataResponseDTO.builder()
                .statDate(entity.getStatDate())
                .scopeType(entity.getScopeType())
                .scopeId(entity.getScopeId())
                .scopeName(scopeName)
                .viewPv(entity.getViewPv())
                .viewUv(entity.getViewUv())
                .lockPv(entity.getLockPv())
                .lockUv(entity.getLockUv())
                .settlementPv(entity.getSettlementPv())
                .settlementUv(entity.getSettlementUv())
                .assistPv(entity.getAssistPv())
                .assistUv(entity.getAssistUv())
                .lockConversionRate(entity.getLockConversionRate())
                .settlementConversionRate(entity.getSettlementConversionRate())
                .build();
    }

    private Response<DashboardDataResponseDTO> denied(String info) {
        return Response.<DashboardDataResponseDTO>builder()
                .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                .info(info)
                .build();
    }

}
