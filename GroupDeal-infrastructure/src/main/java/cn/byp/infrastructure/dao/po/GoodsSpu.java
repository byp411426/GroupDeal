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
 * 商品SPU主表
 * 对应数据库表: goods_spu
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsSpu implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 平台商品ID（业务主键） */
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

    /** 来源：MANUAL/CRAWL/PDD/JD/FILE */
    private String sourceType;

    /** 状态：DRAFT/PENDING_AUDIT/ON_SALE/OFF_SALE/REJECTED */
    private String status;

    /** 审核状态：NONE/PENDING/APPROVED/REJECTED */
    private String auditStatus;

    /** 审核备注 */
    private String auditRemark;

    /** 平台运营权重 */
    private Integer recommendWeight;

    /** 乐观锁版本 */
    private Integer version;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 最低拼团价（聚合字段，来自SKU表） */
    private BigDecimal minGroupPrice;

    /** 最高原价（聚合字段，来自SKU表） */
    private BigDecimal maxOriginalPrice;

    /** 总销量（聚合字段，来自SKU表） */
    private Integer totalSales;

    /** 默认SKU ID（聚合查询字段，取最小sku_id） */
    private Long defaultSkuId;
}
