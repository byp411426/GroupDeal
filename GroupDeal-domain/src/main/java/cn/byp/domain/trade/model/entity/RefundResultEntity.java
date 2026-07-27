package cn.byp.domain.trade.model.entity;

import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundResultEntity {

    private String outTradeNo;
    private RefundSceneEnumVO refundScene;
    private Boolean accepted;
    private String refundStatus;
    private String refundStatusDesc;
    private String message;
}
