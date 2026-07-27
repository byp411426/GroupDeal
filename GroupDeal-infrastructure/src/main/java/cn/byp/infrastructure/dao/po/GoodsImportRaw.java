package cn.byp.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品导入原始数据表
 * 对应数据库表: goods_import_raw
 *
 * @author linnuo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsImportRaw implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增ID */
    private Long id;

    /** 任务ID */
    private String taskId;

    /** 来源平台 */
    private String sourcePlatform;

    /** 第三方商品ID */
    private String externalId;

    /** 原始数据JSON */
    private String rawJson;

    /** 处理状态：PENDING/SUCCESS/ERROR/DUPLICATE */
    private String processStatus;

    /** 处理信息 */
    private String processMsg;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
