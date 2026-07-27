package cn.byp.domain.marketing.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CheckInResultEntity {
    private String userId;
    private boolean signedToday;
    private Integer gainedPoints;
    private Integer availablePoints;
}
