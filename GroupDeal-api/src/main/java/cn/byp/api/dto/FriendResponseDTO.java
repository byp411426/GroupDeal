package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友信息响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FriendResponseDTO {

    private String friendUserId;
    private String friendNickname;
    private Date becomeFriendTime;

}
