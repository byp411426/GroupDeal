package cn.byp.types.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundPayResultMessage {

    private String messageId;
    private String userId;
    private String outTradeNo;
    private Boolean success;
    private String refundTradeNo;
    private String errorCode;
    private String errorInfo;
    private Integer retryCount;
    private Date eventTime;
}
