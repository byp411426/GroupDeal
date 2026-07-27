package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Friend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 好友关系DAO
 */
@Mapper
public interface IFriendDao {

    int insert(Friend friend);

    int insertIgnore(Friend friend);

    Friend queryByUserAndFriend(@Param("userId") String userId, @Param("friendUserId") String friendUserId);

    List<Friend> queryFriendList(@Param("userId") String userId);

    int updateStatus(@Param("userId") String userId, @Param("friendUserId") String friendUserId, @Param("status") Integer status);

    int countFriends(@Param("userId") String userId);

}
