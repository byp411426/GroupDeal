package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description 注册响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterResponseDTO {

    /** 用户ID */
    private String userId;
    /** 昵称 */
    private String nickname;
    /** 登录会话令牌 */
    private String sessionToken;

}
