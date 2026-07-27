package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GoodsImportRaw;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品导入原始数据 Dao（goods_import_raw 表）
 *
 * @author linnuo
 */
@Mapper
public interface IGoodsImportRawDao {

    List<GoodsImportRaw> queryByTaskId(@Param("taskId") String taskId);

    List<GoodsImportRaw> queryPendingByTaskId(@Param("taskId") String taskId, @Param("limit") int limit);

    int updateProcessStatus(@Param("id") Long id, @Param("status") String status, @Param("msg") String msg);
}
