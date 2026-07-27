package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.CategorySourceMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 第三方分类映射 Dao（category_source_mapping 表）
 *
 * @author linnuo
 */
@Mapper
public interface ICategorySourceMappingDao {

    CategorySourceMapping queryByExternalCategory(@Param("sourcePlatform") String sourcePlatform,
                                                    @Param("externalCategoryId") String externalCategoryId);
}
