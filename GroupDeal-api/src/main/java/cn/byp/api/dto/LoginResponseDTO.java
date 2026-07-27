package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description 登录响应DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponseDTO {

    /** 用户ID */
    private String userId;
    /** 昵称 */
    private String nickname;
    /** 角色：USER用户/MERCHANT商家/ADMIN小二 */
    private String role;
    /** 服务端登录会话令牌；前端后续请求通过 X-Session-Token 携带 */
    private String sessionToken;

}
