package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 处理好友申请请求DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HandleFriendRequestDTO {

    private String requestId;
    private String userId;
    private Boolean accept;

}
