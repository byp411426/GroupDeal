package cn.byp.api;

import cn.byp.api.dto.AvailableCouponsResponseDTO;
import cn.byp.api.dto.DrawLotteryRequestDTO;
import cn.byp.api.dto.DrawLotteryResponseDTO;
import cn.byp.api.dto.CheckInResponseDTO;
import cn.byp.api.dto.MarketingOverviewResponseDTO;
import cn.byp.api.response.Response;

import java.math.BigDecimal;

public interface IMarketingService {

    Response<MarketingOverviewResponseDTO> queryMarketingOverview(String userId);

    Response<CheckInResponseDTO> checkIn(String userId);

    Response<DrawLotteryResponseDTO> drawLottery(DrawLotteryRequestDTO requestDTO);

    Response<AvailableCouponsResponseDTO> queryAvailableCoupons(String userId, String goodsId, BigDecimal amount, String source, String channel);

}
