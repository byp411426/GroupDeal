package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友申请表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FriendRequest {

    private Long id;
    private String requestId;
    private String fromUserId;
    private String toUserId;
    private String message;
    private Integer status;
    private Date createTime;
    private Date updateTime;

}
