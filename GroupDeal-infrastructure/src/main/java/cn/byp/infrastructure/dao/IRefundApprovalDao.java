package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.RefundApproval;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IRefundApprovalDao {

    RefundApproval queryByUserIdAndOutTradeNo(@Param("userId") String userId, @Param("outTradeNo") String outTradeNo);

    int insertOrUpdatePending(RefundApproval refundApproval);
}
