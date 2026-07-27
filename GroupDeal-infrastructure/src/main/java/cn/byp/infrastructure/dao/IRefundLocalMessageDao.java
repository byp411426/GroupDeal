package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.RefundLocalMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface IRefundLocalMessageDao {

    void insert(RefundLocalMessage refundLocalMessage);

    int updateMessageStatusSent(@Param("messageId") String messageId);

    int updateMessageStatusConsumed(@Param("messageId") String messageId);

    int updateMessageStatusRetry(@Param("messageId") String messageId,
                                 @Param("nextRetryTime") Date nextRetryTime,
                                 @Param("errorMsg") String errorMsg);

    int updateMessageStatusFail(@Param("messageId") String messageId, @Param("errorMsg") String errorMsg);

    List<RefundLocalMessage> queryNeedRetryMessageList(@Param("limit") Integer limit);

    RefundLocalMessage queryLatestRefundMessage(@Param("userId") String userId, @Param("outTradeNo") String outTradeNo);
}
