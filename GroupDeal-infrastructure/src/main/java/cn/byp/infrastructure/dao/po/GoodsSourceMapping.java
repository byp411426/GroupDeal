package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 第三方商品来源映射表
 * 对应数据库表: goods_source_mapping
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsSourceMapping implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 映射ID */
    private Long id;

    /** 来源平台：PDD/JD/CRAWL/FILE */
    private String sourcePlatform;

    /** 第三方商品ID */
    private String externalSpuId;

    /** 第三方SKU ID（无则空串） */
    private String externalSkuId;

    /** 平台SPU */
    private Long spuId;

    /** 平台SKU */
    private Long skuId;

    /** 来源页面URL */
    private String externalUrl;

    /** 原始数据JSON */
    private String rawData;

    /** 同步状态：SYNCED/PENDING/FAILED */
    private String syncStatus;

    /** 最近同步时间 */
    private LocalDateTime lastSyncTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
