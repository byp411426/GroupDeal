package cn.byp.domain.trade.model.entity;

import cn.byp.domain.trade.model.valobj.RefundApprovalStatusEnumVO;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundApprovalEntity {

    private String approvalId;
    private String userId;
    private String outTradeNo;
    private String orderId;
    private RefundSceneEnumVO refundScene;
    private RefundApprovalStatusEnumVO approvalStatus;
    private String refundReason;
    private String approver;
    private String approvalNote;
    private Date createTime;
    private Date updateTime;
}
