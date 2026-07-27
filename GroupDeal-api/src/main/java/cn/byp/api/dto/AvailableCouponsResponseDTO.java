package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AvailableCouponsResponseDTO {
    private String userId;
    private String goodsId;
    private BigDecimal amount;
    private List<AvailableCouponItemDTO> availableList;
    private List<AvailableCouponItemDTO> unavailableList;
}
