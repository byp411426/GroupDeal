package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品图片表
 * 对应数据库表: goods_image
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsImage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 所属SPU */
    private Long spuId;

    /** 所属SKU（可空） */
    private Long skuId;

    /** 图片URL */
    private String imageUrl;

    /** 类型：MAIN/DETAIL/SKU */
    private String imageType;

    /** 排序 */
    private Integer sortOrder;

    /** 状态（0禁用、1启用） */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;
}
