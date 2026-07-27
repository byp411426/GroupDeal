package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 第三方分类映射表
 * 对应数据库表: category_source_mapping
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategorySourceMapping implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 来源平台 */
    private String sourcePlatform;

    /** 第三方分类ID/名称标识 */
    private String externalCategoryId;

    /** 第三方分类名称 */
    private String externalCategoryName;

    /** 平台分类ID */
    private Long platformCategoryId;

    /** 映射状态：MAPPED/PENDING */
    private String mappingStatus;

    /** 创建时间 */
    private LocalDateTime createTime;
}
