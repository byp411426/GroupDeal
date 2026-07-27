package cn.byp.domain.marketing.model.entity;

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
public class AvailableCouponsEntity {
    private String userId;
    private String goodsId;
    private BigDecimal amount;
    private List<AvailableCouponItemEntity> availableList;
    private List<AvailableCouponItemEntity> unavailableList;
}
