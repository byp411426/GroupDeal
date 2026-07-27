package cn.byp.domain.goods.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品SPU实体
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpuEntity implements Serializable {

    /** 平台商品ID */
    private Long spuId;

    /** 所属商家 */
    private Long merchantId;

    /** 所属店铺 */
    private Long shopId;

    /** 平台主分类 */
    private Long categoryId;

    /** 品牌名 */
    private String brandName;

    /** 商品名称 */
    private String goodsName;

    /** 副标题 */
    private String subTitle;

    /** 主图URL */
    private String mainImage;

    /** 商品详情 */
    private String description;

    /** 来源类型 */
    private String sourceType;

    /** 状态 */
    private String status;

    /** 平台运营权重 */
    private Integer recommendWeight;

    /** 最低拼团价（聚合字段，来自SKU） */
    private BigDecimal minGroupPrice;

    /** 最高原价（聚合字段，来自SKU） */
    private BigDecimal maxOriginalPrice;

    /** 总销量（聚合字段，来自SKU） */
    private Integer totalSales;

    /** 默认SKU ID（商家端编辑用） */
    private Long defaultSkuId;
}
