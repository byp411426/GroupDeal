package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.InviteAssistRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 邀请助力记录DAO
 */
@Mapper
public interface IInviteAssistDao {

    int insert(InviteAssistRecord record);

    InviteAssistRecord queryByInviterAndInvitee(@Param("inviterUserId") String inviterUserId,
                                                @Param("inviteeUserId") String inviteeUserId,
                                                @Param("teamId") String teamId);

}
