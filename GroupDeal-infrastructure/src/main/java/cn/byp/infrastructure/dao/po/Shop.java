package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 店铺表
 * 对应数据库表: shop
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Shop implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 店铺ID（业务主键） */
    private Long shopId;

    /** 所属商家 */
    private Long merchantId;

    /** 店铺名称 */
    private String shopName;

    /** 店铺Logo */
    private String logo;

    /** 店铺简介 */
    private String description;

    /** 状态（0禁用、1启用） */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
