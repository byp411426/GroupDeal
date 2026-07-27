package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品图片 Dao（goods_image 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsImageDao {

    /**
     * 按SPU ID查询全部图片
     */
    List<GoodsImage> queryBySpuId(@Param("spuId") Long spuId);

    /**
     * 查询SPU主图
     */
    GoodsImage queryMainImageBySpuId(@Param("spuId") Long spuId);

    // P2-2: 商家端写操作
    void insertGoodsImage(@Param("spuId") Long spuId, @Param("imageUrl") String imageUrl, @Param("sortOrder") int sortOrder);
}
