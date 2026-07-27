package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 排行榜条目DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RankingItemDTO {

    private Integer rank;
    private String userId;
    private Double score;
    private String rankingType;

}
