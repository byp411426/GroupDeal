package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsSourceMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 第三方商品来源映射 Dao（goods_source_mapping 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsSourceMappingDao {

    GoodsSourceMapping queryByExternalId(@Param("sourcePlatform") String sourcePlatform,
                                         @Param("externalSpuId") String externalSpuId);
}
