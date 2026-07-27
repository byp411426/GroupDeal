package cn.byp.domain.trade.service.refund;

import cn.byp.domain.trade.model.entity.RefundOrderCommandEntity;
import cn.byp.domain.trade.model.entity.RefundOrderEntity;
import cn.byp.domain.trade.model.entity.RefundResultEntity;
import cn.byp.domain.trade.model.valobj.RefundSceneEnumVO;
import cn.byp.types.mq.RefundStockRollbackMessage;

public interface IRefundOrderStrategy {

    RefundSceneEnumVO refundScene();

    RefundResultEntity refundOrder(RefundOrderCommandEntity commandEntity, RefundOrderEntity refundOrderEntity);

    void reverseStock(RefundStockRollbackMessage rollbackMessage);
}
