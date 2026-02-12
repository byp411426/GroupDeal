package cn.byp.domain.trade.service;

import cn.byp.domain.trade.adapter.repository.ITradeRepository;
import cn.byp.domain.trade.model.aggregate.GroupBuyOrderAggregate;
import cn.byp.domain.trade.model.entity.MarketPayOrderEntity;
import cn.byp.domain.trade.model.entity.PayActivityEntity;
import cn.byp.domain.trade.model.entity.PayDiscountEntity;
import cn.byp.domain.trade.model.entity.UserEntity;
import cn.byp.domain.trade.model.valobj.GroupBuyProgressVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TradeOrderService implements ITradeOrderService {

    @Resource
    private ITradeRepository repository;

    @Override
    public MarketPayOrderEntity queryNoPayMarketPayOrderByOutTradeNo(String userId, String outTradeNo) {
        //查询没有支付的拼团订单，通过外部单号
        return repository.queryMarketPayOrderEntityByOutTradeNo(userId, outTradeNo);
    }

    @Override
    public GroupBuyProgressVO queryGroupBuyProgress(String teamId) {
        //查询拼单进度
        return repository.queryGroupBuyProgress(teamId);
    }

    @Override
    public MarketPayOrderEntity lockMarketPayOrder(UserEntity userEntity, PayActivityEntity payActivityEntity, PayDiscountEntity payDiscountEntity) {
        //进行一个锁单操作
        //聚合对象
        GroupBuyOrderAggregate groupBuyOrderAggregate = new GroupBuyOrderAggregate();
        groupBuyOrderAggregate.setUserEntity(userEntity);
        groupBuyOrderAggregate.setPayActivityEntity(payActivityEntity);
        groupBuyOrderAggregate.setPayDiscountEntity(payDiscountEntity);
        return repository.lockMarketPayOrder(groupBuyOrderAggregate);
    }
}
