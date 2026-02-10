package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.activity.adapter.repository.IActivityRepository;
import cn.byp.domain.activity.model.valobj.DiscountTypeEum;
import cn.byp.domain.activity.model.valobj.GroupBuyActivityDiscountVO;
import cn.byp.domain.activity.model.valobj.ScSkuActivityVO;
import cn.byp.domain.activity.model.valobj.SkuVO;
import cn.byp.infrastructure.dao.IGroupBuyActivityDao;
import cn.byp.infrastructure.dao.IGroupBuyDiscountDao;
import cn.byp.infrastructure.dao.IScSkuActivityDao;
import cn.byp.infrastructure.dao.ISkuDao;
import cn.byp.infrastructure.dao.po.GroupBuyActivity;
import cn.byp.infrastructure.dao.po.GroupBuyDiscount;
import cn.byp.infrastructure.dao.po.ScSkuActivity;
import cn.byp.infrastructure.dao.po.Sku;
import cn.byp.infrastructure.dcc.DCCService;
import cn.byp.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import org.redisson.api.RBitSet;
import org.springframework.stereotype.Repository;



@Repository
public class ActivityRepository implements IActivityRepository {

    @Resource
    private IGroupBuyActivityDao groupBuyActivityDao;
   @Resource
    private IGroupBuyDiscountDao groupBuyDiscountDao;
   @Resource
   private ISkuDao skuDao;
   @Resource
   private IScSkuActivityDao scSkuActivityDao;
   @Resource
   private IRedisService redisService;

   @Resource
   private DCCService dccService;



    @Override
    public GroupBuyActivityDiscountVO queryGroupBuyActivityDiscountVO(Long activityID) {

        //根据拼团渠道查询配置中最新的一个有效的活动
        GroupBuyActivity groupBuyActivityReq = new GroupBuyActivity();
        //设置查询活动的ID
        groupBuyActivityReq.setActivityId(activityID);

        GroupBuyActivity groupBuyActivityRes = groupBuyActivityDao.queryValidGroupBuyActivityById(groupBuyActivityReq);

        //从查询结果中获取优惠ID
        String discountId = groupBuyActivityRes.getDiscountId();

        //然后根据优惠ID去查询对应的优惠配置
        GroupBuyDiscount groupBuyDiscountRes = groupBuyDiscountDao.queryGroupBuyActivityDiscountByDiscountId(discountId);

        //构造折扣配置类型
        GroupBuyActivityDiscountVO.GroupBuyDiscount groupBuyDiscount = GroupBuyActivityDiscountVO.GroupBuyDiscount.builder().discountName(groupBuyDiscountRes.getDiscountName())
                .discountDesc(groupBuyDiscountRes.getDiscountDesc())
                .discountType(DiscountTypeEum.getByCode(groupBuyDiscountRes.getDiscountType()))
                .marketPlan(groupBuyDiscountRes.getMarketPlan())
                .marketExpr(groupBuyDiscountRes.getMarketExpr())
                .tagId(groupBuyDiscountRes.getTagId())
                .build();
        //构造活动视图对象
        return GroupBuyActivityDiscountVO.builder()
                .activityId(groupBuyActivityRes.getActivityId())
                .activityName(groupBuyActivityRes.getActivityName())
                .groupBuyDiscount(groupBuyDiscount)
                .groupType(groupBuyActivityRes.getGroupType())
                .takeLimitCount(groupBuyActivityRes.getTakeLimitCount())
                .target(groupBuyActivityRes.getTarget())
                .validTime(groupBuyActivityRes.getValidTime())
                .status(groupBuyActivityRes.getStatus())
                .startTime(groupBuyActivityRes.getStartTime())
                .endTime(groupBuyActivityRes.getEndTime())
                .tagId(groupBuyActivityRes.getTagId())
                .tagScope(groupBuyActivityRes.getTagScope())
                .build();
    }



    @Override
    public SkuVO querySkuByGoodsId(String goodsId) {
        Sku sku = skuDao.querySkuByGoodsId(goodsId);
        return SkuVO.builder().goodsId(sku.getGoodsId())
                .goodsName(sku.getGoodsName())
                .originalPrice(sku.getOriginalPrice()).build();
    }

    @Override
    public ScSkuActivityVO querySCSkuActivityBySCGoodsId(String source, String channel, String goodsID) {
        //首先先根据商品ID查询对应的活动ID，需要那个商品活动对应配置表
        ScSkuActivity scSkuActivityReq = new ScSkuActivity();
        scSkuActivityReq.setSource(source);
        scSkuActivityReq.setChannel(channel);
        scSkuActivityReq.setGoodsId(goodsID);
        ScSkuActivity scSkuActivity = scSkuActivityDao.querySCSkuActivityBySCGoodsId(scSkuActivityReq);

        return ScSkuActivityVO.builder()
                .source(scSkuActivity.getSource())
                .chanel(scSkuActivity.getChannel())
                .activityId(scSkuActivity.getActivityId())
                .goodsId(scSkuActivity.getGoodsId())
                .build();
    }
    @Override
    public boolean isTagCrowdRange(String tagId, String userId) {
        RBitSet bitSet = redisService.getBitSet(tagId);
        if (!bitSet.isExists()) return true;
        // 判断用户是否存在人群中
        return bitSet.get(redisService.getIndexFromUserId(userId));
    }

    @Override
    public boolean downgradeSwitch() {
        return dccService.isDowngradeSwitch();
    }

    @Override
    public boolean cutRange(String userId) {
        return dccService.isCutRange(userId);
    }
}
