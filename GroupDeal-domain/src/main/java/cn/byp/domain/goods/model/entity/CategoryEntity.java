package cn.byp.domain.goods.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 分类实体（含子分类，用于分类树）
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryEntity implements Serializable {

    /** 分类ID */
    private Long categoryId;

    /** 父分类ID（0=根） */
    private Long parentId;

    /** 分类名称 */
    private String categoryName;

    /** 分类路径，如 /10/1001/ */
    private String categoryPath;

    /** 层级（1一级、2二级） */
    private Integer categoryLevel;

    /** 排序 */
    private Integer sortOrder;

    /** 图标 */
    private String icon;

    /** 子分类 */
    private List<CategoryEntity> children;
}
