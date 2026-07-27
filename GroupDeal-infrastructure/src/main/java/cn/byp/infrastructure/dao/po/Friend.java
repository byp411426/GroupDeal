package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友关系表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Friend {

    private Long id;
    private String userId;
    private String friendUserId;
    private String nickname;
    private Integer status;
    private Date createTime;
    private Date updateTime;

}
