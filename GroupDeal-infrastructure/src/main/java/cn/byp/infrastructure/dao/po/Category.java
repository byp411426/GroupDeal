package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 平台商品分类树
 * 对应数据库表: goods_category（含 category_path 避免递归查询）
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 分类ID（业务主键） */
    private Long categoryId;

    /** 父分类ID（0=根） */
    private Long parentId;

    /** 分类名称 */
    private String categoryName;

    /** 分类路径，如 /10/1001/ */
    private String categoryPath;

    /** 层级（1一级、2二级） */
    private Integer categoryLevel;

    /** 排序（越小越靠前） */
    private Integer sortOrder;

    /** 分类图标URL */
    private String icon;

    /** 状态（0禁用、1启用） */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
