package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友申请响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FriendRequestResponseDTO {

    private String requestId;
    private String fromUserId;
    private String toUserId;
    private String message;
    private Integer status;
    private String statusDesc;
    private Date createTime;

}
