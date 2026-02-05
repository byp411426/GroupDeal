package cn.byp.domain.activity.service.discount;

import cn.byp.domain.activity.model.valobj.DiscountTypeEum;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.Objects;

@Slf4j
public abstract class AbstractDiscountCalculateService implements IDiscountCalculateService {

    /**
     * 最低支付 1 分钱，避免优惠后出现 0 或负数金额。
     */
    protected static final BigDecimal MIN_PAYABLE_AMOUNT = new BigDecimal("0.01");

    @Override
    public BigDecimal calculate(String userId, BigDecimal originalPrice, GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount) {
        Objects.requireNonNull(originalPrice, "originalPrice must not be null");
        Objects.requireNonNull(groupBuyDiscount, "groupBuyDiscount must not be null");

        if (DiscountTypeEum.TAG.equals(groupBuyDiscount.getDiscountType())) {
            //如果有人群标签，就判断一下是否在范围呢
            boolean isCrowdRange = isCrowdRange(userId, groupBuyDiscount.getTagId());
            if (!isCrowdRange) {
                return ensureMinPayable(originalPrice);
            }

        }
        log.info("优惠策略折扣计算: plan={} type={}", groupBuyDiscount.getMarketPlan(), groupBuyDiscount.getDiscountType() == null ? null : groupBuyDiscount.getDiscountType().getCode());

        BigDecimal deductionPrice = doCalculate(originalPrice, groupBuyDiscount);
        return ensureMinPayable(deductionPrice);
    }

    protected abstract BigDecimal doCalculate(BigDecimal originalPrice, GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount);

    /**
     * 人群标签过滤（默认放行）。如果后续对接标签中心/人群圈选，可在实现类覆写该方法。
     */
    protected boolean isCrowdRange(String userId, String tagId) {
        return true;
    }

    /**
     * 统一兜底：优惠计算结果不能小于等于 0。
     */
    protected BigDecimal ensureMinPayable(BigDecimal price) {
        Objects.requireNonNull(price, "price must not be null");
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            return MIN_PAYABLE_AMOUNT;
        }
        return price;
    }
}
