package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PointAccountEntity {
    private String userId;
    private Integer totalEarnedPoints;
    private Integer totalConsumePoints;
    private Integer availablePoints;
    private Integer frozenPoints;
}
