package cn.byp.domain.activity.service.discount.impl;

import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.service.discount.AbstractDiscountCalculateService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 直减
 * @create 2024-12-22 09:24
 */
@Service("ZJ")
public class ZJCalculateService extends AbstractDiscountCalculateService {

    @Override
    public BigDecimal doCalculate(BigDecimal originalPrice, GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount) {
        // 折扣表达式 - 直减为扣减金额
        String marketExpr = groupBuyDiscount.getMarketExpr();

        // 折扣价格
        return originalPrice.subtract(new BigDecimal(marketExpr));
    }

}
