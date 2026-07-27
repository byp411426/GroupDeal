package cn.byp.domain.goods.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品SKU实体
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkuEntity implements Serializable {

    /** 平台SKU ID */
    private Long skuId;

    /** 所属SPU */
    private Long spuId;

    /** 平台SKU编码（=legacy sku.goods_id） */
    private String skuCode;

    /** 规格名称 */
    private String skuName;

    /** 规格JSON */
    private String specJson;

    /** 原价 */
    private BigDecimal originalPrice;

    /** 售价 */
    private BigDecimal salePrice;

    /** 拼团价 */
    private BigDecimal groupPrice;

    /** 可用库存 */
    private Integer stock;

    /** 已锁定库存 */
    private Integer lockedStock;

    /** 销量 */
    private Integer salesCount;

    /** 是否默认SKU */
    private Boolean isDefault;

    /** 状态（0下架、1上架） */
    private Integer status;
}
