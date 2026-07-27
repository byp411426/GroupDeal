package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品分类 Dao（goods_category 表）
 *
 * @author linnuo
 */
@Mapper
public interface ICategoryDao {

    /**
     * 查询全部启用分类
     */
    List<Category> queryAllCategories();

    /**
     * 按层级查询（1一级、2二级）
     */
    List<Category> queryByLevel(@Param("categoryLevel") Integer categoryLevel);

    /**
     * 按父分类查询子分类
     */
    List<Category> queryByParentId(@Param("parentId") Long parentId);

    /**
     * 按分类ID查询单条
     */
    Category queryByCategoryId(@Param("categoryId") Long categoryId);
}
