package cn.byp.domain.trade.model.entity;

import cn.byp.domain.trade.model.valobj.RefundMessageStatusEnumVO;
import cn.byp.domain.trade.model.valobj.RefundMessageTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundLocalMessageEntity {

    private String messageId;
    private String userId;
    private String outTradeNo;
    private RefundMessageTypeEnumVO messageType;
    private RefundMessageStatusEnumVO messageStatus;
    private String messageBody;
    private Integer retryCount;
    private Date nextRetryTime;
    private String errorMsg;
}
