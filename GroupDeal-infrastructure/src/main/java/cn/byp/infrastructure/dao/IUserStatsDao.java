package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.UserStats;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 用户统计DAO
 */
@Mapper
public interface IUserStatsDao {

    int insertIgnore(UserStats stats);

    UserStats queryByUserId(@Param("userId") String userId);

    int incrementGroupBuyCount(@Param("userId") String userId);

    int incrementGroupBuyAmount(@Param("userId") String userId, @Param("amount") BigDecimal amount);

    int incrementInviteCount(@Param("userId") String userId);

    int updateFriendCount(@Param("userId") String userId, @Param("count") int count);

}
