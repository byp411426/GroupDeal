package cn.byp.domain.goods.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 商品详情聚合实体（SPU + SKU列表 + 图片列表 + 店铺信息）
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsDetailEntity implements Serializable {

    /** SPU信息 */
    private SpuEntity spu;

    /** SKU列表 */
    private List<SkuEntity> skuList;

    /** 默认SKU */
    private SkuEntity defaultSku;

    /** 图片URL列表 */
    private List<String> images;

    /** 店铺名称 */
    private String shopName;

    /** 店铺Logo */
    private String shopLogo;

    /** 商家名称 */
    private String merchantName;

    /** 分类名称 */
    private String categoryName;
}
