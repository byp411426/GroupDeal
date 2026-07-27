package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.GroupBuyOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;
import java.util.Date;

/**
 * @author Fuzhengwei bugstack.cn @小傅哥
 * @description 用户拼单
 * @create 2025-01-11 10:33
 */
@Mapper
public interface IGroupBuyOrderDao {

    void insert(GroupBuyOrder groupBuyOrder);

    int updateAddLockCount(String teamId);

    int updateSubtractionLockCount(String teamId);

    int updateSubtractionCompleteCount(String teamId);

    int updateOrderStatus2IN_PROGRESS(String teamId);

    GroupBuyOrder queryGroupBuyProgress(String teamId);


    GroupBuyOrder queryGroupBuyTeamByTeamId(String teamId);

    int updateAddCompleteCount(String teamId);

    int updateOrderStatus2COMPLETE(String teamId);

    Integer queryAllTeamCount(@Param("teamIds") Set<String> teamIds);

    Integer queryAllTeamCompleteCount(@Param("teamIds") Set<String> teamIds);

    Integer queryAllUserCount(@Param("teamIds") Set<String> teamIds);

    List<GroupBuyOrder> queryGroupBuyProgressByTeamIds(@Param("teamIds") Set<String> teamIds);

    /**
     * 查询已到期但仍在拼单中的团
     */
    List<GroupBuyOrder> queryExpiredTeams(@Param("limit") int limit);

    /**
     * 将团状态更新为失败（status=2）
     */
    int updateOrderStatus2FAIL(@Param("teamId") String teamId);

    /**
     * 刷新所有进行中 mock 团的过期时间（is_mock=1 AND status=0）
     */
    int refreshMockInProgressTeamValidity(@Param("validEndTime") Date validEndTime);

    /**
     * 统计进行中 mock 团数量
     */
    int countMockInProgressTeams();
}
