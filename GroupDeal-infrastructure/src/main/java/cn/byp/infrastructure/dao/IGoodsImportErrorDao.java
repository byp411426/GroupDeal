package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsImportError;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品导入错误 Dao（goods_import_error 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsImportErrorDao {

    int insert(GoodsImportError error);

    List<GoodsImportError> queryByTaskId(@Param("taskId") String taskId);
}
