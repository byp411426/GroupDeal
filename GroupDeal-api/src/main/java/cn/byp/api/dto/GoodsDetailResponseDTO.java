package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品详情 DTO
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsDetailResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品SPU ID */
    private Long spuId;

    /** 商品名称 */
    private String goodsName;

    /** 副标题 */
    private String subTitle;

    /** 主图URL */
    private String mainImage;

    /** 商品详情 */
    private String description;

    /** 品牌名 */
    private String brandName;

    /** 分类ID */
    private Long categoryId;

    /** 分类名称 */
    private String categoryName;

    /** 店铺名称 */
    private String shopName;

    /** 店铺Logo */
    private String shopLogo;

    /** 商家名称 */
    private String merchantName;

    /** 图片URL列表 */
    private List<String> images;

    /** SKU列表 */
    private List<SkuDTO> skuList;

    /** 默认SKU */
    private SkuDTO defaultSku;

    /**
     * SKU信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkuDTO implements Serializable {
        /** SKU ID */
        private Long skuId;
        /** SKU编码（=legacy goods_id） */
        private String skuCode;
        /** 规格名称 */
        private String skuName;
        /** 原价 */
        private BigDecimal originalPrice;
        /** 售价 */
        private BigDecimal salePrice;
        /** 拼团价 */
        private BigDecimal groupPrice;
        /** 库存 */
        private Integer stock;
        /** 销量 */
        private Integer salesCount;
        /** 是否默认 */
        private Boolean isDefault;
    }
}
