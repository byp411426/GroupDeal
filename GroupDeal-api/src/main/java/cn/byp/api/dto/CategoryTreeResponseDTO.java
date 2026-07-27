package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 分类树 DTO
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryTreeResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分类ID */
    private Long categoryId;

    /** 分类名称 */
    private String categoryName;

    /** 层级 */
    private Integer categoryLevel;

    /** 排序 */
    private Integer sortOrder;

    /** 图标 */
    private String icon;

    /** 子分类 */
    private List<CategoryTreeResponseDTO> children;
}
