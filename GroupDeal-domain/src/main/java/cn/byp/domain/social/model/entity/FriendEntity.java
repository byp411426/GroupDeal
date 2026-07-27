package cn.byp.domain.social.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友关系实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FriendEntity {

    private String userId;
    private String friendUserId;
    private String friendNickname;
    private Integer status;
    private Date createTime;

}
