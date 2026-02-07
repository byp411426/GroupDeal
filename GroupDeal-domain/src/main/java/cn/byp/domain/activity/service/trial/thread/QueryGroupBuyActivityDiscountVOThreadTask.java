package cn.byp.domain.activity.service.trial.thread;

import cn.byp.domain.activity.adapter.repository.IActivityRepository;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.model.valobj.ScSkuActivityVO;
import jakarta.annotation.Resource;

import java.util.concurrent.Callable;

public class QueryGroupBuyActivityDiscountVOThreadTask implements Callable<GroupBuyActivityDiscountVO> {

    private final String source;
    private final String  channel;
    private final String  goodsId;
    private final IActivityRepository repository;

    public QueryGroupBuyActivityDiscountVOThreadTask(String source, String channel, String goodsId, IActivityRepository repository) {
        this.source = source;
        this.channel = channel;
        this.goodsId = goodsId;
        this.repository = repository;
    }

    @Override
    public GroupBuyActivityDiscountVO call() throws Exception {
        //先根据sc和商品ID去查活动信息
        ScSkuActivityVO scSkuActivityVO = repository.querySCSkuActivityBySCGoodsId(source, channel, goodsId);
        //再根据活动ID去查活动配置
        GroupBuyActivityDiscountVO groupBuyActivityDiscountVO = repository.queryGroupBuyActivityDiscountVO(scSkuActivityVO.getActivityId());
        return groupBuyActivityDiscountVO;
    }
}
