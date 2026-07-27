package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品列表项 DTO
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsListResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品SPU ID */
    private Long spuId;

    /** 商品名称 */
    private String goodsName;

    /** 副标题 */
    private String subTitle;

    /** 主图URL */
    private String mainImage;

    /** 品牌名 */
    private String brandName;

    /** 分类ID */
    private Long categoryId;

    /** 拼团价（最低） */
    private BigDecimal groupPrice;

    /** 原价 */
    private BigDecimal originalPrice;

    /** 销量 */
    private Integer salesCount;

    /** 店铺名称 */
    private String shopName;

    /** 运营权重 */
    private Integer recommendWeight;

    /** 商品状态（商家端：ON_SALE/OFF_SALE） */
    private String status;

    /** 默认SKU ID（商家端编辑价格/库存用） */
    private Long defaultSkuId;
}
