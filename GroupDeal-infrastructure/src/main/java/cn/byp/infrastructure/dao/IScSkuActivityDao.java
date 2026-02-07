package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.ScSkuActivity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IScSkuActivityDao {
    //查询商品ID和活动ID对应关系，根据商品ID去查对应的记录

    ScSkuActivity querySCSkuActivityBySCGoodsId(ScSkuActivity scSkuActivityReq);
}
