package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @description 用户表
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class User {

    /** 自增ID */
    private Long id;
    /** 用户ID（登录用户名） */
    private String userId;
    /** 密码（MD5加密） */
    private String password;
    /** 昵称 */
    private String nickname;
    /** 状态（0禁用、1启用） */
    private Integer status;
    /** 角色（USER用户/MERCHANT商家/ADMIN小二） */
    private String role;
    /** 创建时间 */
    private Date createTime;
    /** 更新时间 */
    private Date updateTime;

}
