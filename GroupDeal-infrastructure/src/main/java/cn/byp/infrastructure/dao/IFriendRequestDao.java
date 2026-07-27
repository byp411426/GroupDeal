package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.FriendRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 好友申请DAO
 */
@Mapper
public interface IFriendRequestDao {

    int insert(FriendRequest request);

    FriendRequest queryByRequestId(@Param("requestId") String requestId);

    List<FriendRequest> queryPendingByToUserId(@Param("toUserId") String toUserId);

    int updateStatus(@Param("requestId") String requestId, @Param("status") Integer status);

    FriendRequest queryPendingByFromAndTo(@Param("fromUserId") String fromUserId, @Param("toUserId") String toUserId);

}
