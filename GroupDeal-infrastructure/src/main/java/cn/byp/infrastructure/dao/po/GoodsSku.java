package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品SKU规格表
 * 对应数据库表: goods_sku
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsSku implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 平台SKU ID（业务主键） */
    private Long skuId;

    /** 所属SPU */
    private Long spuId;

    /** 平台SKU编码（=legacy sku.goods_id，拼团链路桥接） */
    private String skuCode;

    /** 规格名称 */
    private String skuName;

    /** 规格JSON（颜色/尺寸/容量等） */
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

    /** 是否默认SKU（1=拼团桥接SKU） */
    private Integer isDefault;

    /** 状态（0下架、1上架） */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
