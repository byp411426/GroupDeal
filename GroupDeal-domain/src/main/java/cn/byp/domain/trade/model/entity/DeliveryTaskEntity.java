package cn.byp.domain.trade.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeliveryTaskEntity {

    private String userId;
    private String teamId;
    private String outTradeNo;
    private Integer deliveryCount;
    private String deliveryMsg;

}
