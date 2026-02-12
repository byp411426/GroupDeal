package cn.byp.api;

import cn.byp.api.dto.LockMarketPayOrderRequestDTO;
import cn.byp.api.dto.LockMarketPayOrderResponseDTO;
import cn.byp.api.response.Response;

public interface IMarketTradeService {

    Response<LockMarketPayOrderResponseDTO> lockMarketPayOrder(LockMarketPayOrderRequestDTO lockMarketPayOrderRequestDTO);

}
