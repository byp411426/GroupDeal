package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CheckInResponseDTO {
    private String userId;
    private boolean signedToday;
    private Integer gainedPoints;
    private Integer availablePoints;
}
