package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.RiskControlLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 风控日志DAO
 */
@Mapper
public interface IRiskControlDao {

    int insert(RiskControlLog log);

    List<RiskControlLog> queryByUserId(@Param("userId") String userId, @Param("limit") int limit);

}
