package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsImportTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品导入任务 Dao（goods_import_task 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsImportTaskDao {

    GoodsImportTask queryByTaskId(@Param("taskId") String taskId);
}
