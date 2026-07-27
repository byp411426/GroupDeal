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
public class DeliveryTask {

    private Long id;
    private String userId;
    private String teamId;
    private String outTradeNo;
    private Integer deliveryCount;
    private Integer deliveryStatus;
    private String deliveryMsg;
    private Date createTime;
    private Date updateTime;

}
