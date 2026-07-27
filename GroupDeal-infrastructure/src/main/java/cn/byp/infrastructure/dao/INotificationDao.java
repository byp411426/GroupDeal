package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内通知DAO
 */
@Mapper
public interface INotificationDao {

    int insert(Notification notification);

    List<Notification> queryByUserId(@Param("userId") String userId, @Param("isRead") Integer isRead, @Param("limit") int limit);

    int countUnread(@Param("userId") String userId);

    int markRead(@Param("notificationId") String notificationId);

    int markAllRead(@Param("userId") String userId);

}
