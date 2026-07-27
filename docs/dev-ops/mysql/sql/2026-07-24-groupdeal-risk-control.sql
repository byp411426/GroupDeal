-- 风控日志表
CREATE TABLE IF NOT EXISTS `risk_control_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `log_id` VARCHAR(64) NOT NULL COMMENT '日志ID',
    `user_id` VARCHAR(64) NOT NULL COMMENT '用户ID',
    `action` VARCHAR(64) NOT NULL COMMENT '操作类型',
    `client_ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
    `device_id` VARCHAR(128) DEFAULT NULL COMMENT '设备指纹',
    `risk_type` VARCHAR(32) DEFAULT NULL COMMENT '风控类型',
    `risk_level` VARCHAR(16) DEFAULT NULL COMMENT '风控等级',
    `risk_desc` VARCHAR(256) DEFAULT NULL COMMENT '风控描述',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_log_id` (`log_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控日志表';
