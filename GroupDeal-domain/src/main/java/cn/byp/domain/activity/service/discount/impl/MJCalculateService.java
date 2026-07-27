package cn.byp.domain.activity.service.discount.impl;

import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.service.discount.AbstractDiscountCalculateService;
import cn.byp.types.common.Constants;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service("MJ")
public class MJCalculateService extends AbstractDiscountCalculateService {
    @Override
    protected BigDecimal doCalculate(BigDecimal originalPrice, GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount) {
        //满减公式
        String marketExpr = groupBuyDiscount.getMarketExpr();
        String[] split = marketExpr.split(Constants.SPLIT);
        BigDecimal x = new BigDecimal(split[0]);
        BigDecimal y = new BigDecimal(split[1]);
        //很简单，满减就是满x就减去优惠的钱y
        if(originalPrice.compareTo(x)<0){
            return originalPrice;
        }
        return originalPrice.subtract(y);
    }
}
