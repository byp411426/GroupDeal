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
public class UserBlacklist {
    private Long id;
    private String userId;
    private String blockType;
    private String blockReason;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
