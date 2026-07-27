package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundLocalMessage {

    private Long id;
    private String messageId;
    private String userId;
    private String outTradeNo;
    private String messageType;
    private Integer messageStatus;
    private String messageBody;
    private Integer retryCount;
    private Date nextRetryTime;
    private String errorMsg;
    private Date createTime;
    private Date updateTime;
}
