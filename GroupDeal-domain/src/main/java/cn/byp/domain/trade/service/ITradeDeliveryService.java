package cn.byp.domain.trade.service;

import java.util.Map;

public interface ITradeDeliveryService {

    Map<String, Integer> execDeliveryJob() throws Exception;

}
