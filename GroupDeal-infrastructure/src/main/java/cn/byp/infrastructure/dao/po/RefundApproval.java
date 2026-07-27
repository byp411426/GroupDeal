package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundApproval {

    private Long id;
    private String approvalId;
    private String userId;
    private String outTradeNo;
    private String orderId;
    private String refundScene;
    private Integer approvalStatus;
    private String refundReason;
    private String approver;
    private String approvalNote;
    private Date createTime;
    private Date updateTime;
}
