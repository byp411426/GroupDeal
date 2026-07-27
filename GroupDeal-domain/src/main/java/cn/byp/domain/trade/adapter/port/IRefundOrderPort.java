package cn.byp.domain.trade.adapter.port;

import cn.byp.types.mq.RefundCommandMessage;
import cn.byp.types.mq.RefundStockRollbackMessage;

public interface IRefundOrderPort {

    void sendRefundCommand(RefundCommandMessage message);

    void sendStockRollbackMessage(RefundStockRollbackMessage message);
}
