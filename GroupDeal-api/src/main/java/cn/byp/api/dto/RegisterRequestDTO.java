package cn.byp.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description 注册请求DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequestDTO {

    /** 用户ID */
    private String userId;
    /** 密码 */
    private String password;
    /** 昵称 */
    private String nickname;

}
