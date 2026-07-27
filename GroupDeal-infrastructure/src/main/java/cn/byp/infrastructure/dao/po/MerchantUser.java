package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商家用户关联表
 * 对应数据库表: merchant_user
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 商家ID */
    private Long merchantId;

    /** 店铺ID（空=商家全部店铺） */
    private Long shopId;

    /** 用户ID（关联user表） */
    private String userId;

    /** 商家内角色：OWNER/STAFF */
    private String merchantRole;

    /** 状态（0禁用、1启用） */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;
}
