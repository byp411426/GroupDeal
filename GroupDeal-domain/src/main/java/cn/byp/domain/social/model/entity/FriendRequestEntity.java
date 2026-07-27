package cn.byp.domain.social.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友申请实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FriendRequestEntity {

    private String requestId;
    private String fromUserId;
    private String toUserId;
    private String message;
    private Integer status;
    private Date createTime;

}
