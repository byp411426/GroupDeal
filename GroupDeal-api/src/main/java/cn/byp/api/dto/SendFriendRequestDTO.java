package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发送好友申请请求DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SendFriendRequestDTO {

    private String fromUserId;
    private String toUserId;
    private String message;

}
