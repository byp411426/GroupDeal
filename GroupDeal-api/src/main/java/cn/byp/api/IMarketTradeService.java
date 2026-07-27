package cn.byp.api;

import cn.byp.api.dto.*;
import cn.byp.api.response.Response;

import java.util.List;

public interface IMarketTradeService {

    Response<LockMarketPayOrderResponseDTO> lockMarketPayOrder(LockMarketPayOrderRequestDTO lockMarketPayOrderRequestDTO);

    /**
     * 营销结算
     *
     * @param requestDTO 结算商品信息
     * @return 结算结果信息
     */
    Response<SettlementMarketPayOrderResponseDTO> settlementMarketPayOrder(SettlementMarketPayOrderRequestDTO requestDTO);

    /**
     * 取消订单
     *
     * @param requestDTO 取消订单请求
     * @return 取消结果
     */
    Response<Boolean> cancelOrder(CancelOrderRequestDTO requestDTO);

    /**
     * 退单
     *
     * @param requestDTO 退单请求
     * @return 退单结果
     */
    Response<RefundOrderResponseDTO> refundOrder(RefundOrderRequestDTO requestDTO);

    /**
     * 查询用户订单列表
     *
     * @param userId 用户ID
     * @return 订单列表
     */
    Response<List<UserOrderListResponseDTO>> queryUserOrderList(String userId);

}
