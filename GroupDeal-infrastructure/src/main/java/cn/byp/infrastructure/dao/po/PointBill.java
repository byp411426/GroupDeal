package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PointBill {
    private Long id;
    private String bizId;
    private String userId;
    private String billType;
    private Integer changePoints;
    private Integer beforeAvailablePoints;
    private Integer afterAvailablePoints;
    private String remark;
    private Date createTime;
}
