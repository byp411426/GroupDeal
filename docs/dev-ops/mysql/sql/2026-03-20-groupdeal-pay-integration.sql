CREATE DATABASE IF NOT EXISTS `group_buy_market` DEFAULT CHARACTER SET utf8mb4;
USE `group_buy_market`;

SET @db_name = DATABASE();

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order'
          AND COLUMN_NAME = 'team_id'
    ),
    'ALTER TABLE group_buy_order MODIFY COLUMN team_id VARCHAR(32) NOT NULL COMMENT ''拼单组队ID''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'coupon_discount_price'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN coupon_discount_price DECIMAL(10,2) DEFAULT 0.00 COMMENT ''优惠券抵扣金额'' AFTER deduction_price'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'coupon_id'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN coupon_id VARCHAR(64) DEFAULT NULL COMMENT ''用户优惠券ID'' AFTER pay_price'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'coupon_name'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN coupon_name VARCHAR(128) DEFAULT NULL COMMENT ''优惠券名称'' AFTER coupon_id'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'coupon_type'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN coupon_type VARCHAR(32) DEFAULT NULL COMMENT ''优惠券类型'' AFTER coupon_name'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'team_id'
    ),
    'ALTER TABLE group_buy_order_list MODIFY COLUMN team_id VARCHAR(32) NOT NULL COMMENT ''拼单组队ID''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'order_id'
    ),
    'ALTER TABLE group_buy_order_list MODIFY COLUMN order_id VARCHAR(32) NOT NULL COMMENT ''订单ID''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'out_trade_no'
    ),
    'ALTER TABLE group_buy_order_list MODIFY COLUMN out_trade_no VARCHAR(32) NOT NULL COMMENT ''外部交易单号-确保外部调用唯一幂等''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'delivery_status'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN delivery_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''发货状态；0未发货、1已发货'' AFTER out_trade_time'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'delivery_time'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN delivery_time DATETIME DEFAULT NULL COMMENT ''发货时间'' AFTER delivery_status'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'group_buy_order_list'
          AND COLUMN_NAME = 'delivery_msg'
    ),
    'SELECT 1',
    'ALTER TABLE group_buy_order_list ADD COLUMN delivery_msg VARCHAR(128) DEFAULT NULL COMMENT ''发货备注'' AFTER delivery_time'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'notify_task'
          AND COLUMN_NAME = 'team_id'
    ),
    'ALTER TABLE notify_task MODIFY COLUMN team_id VARCHAR(32) NOT NULL COMMENT ''拼单组队ID''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'notify_task'
          AND COLUMN_NAME = 'parameter_json'
    ),
    'ALTER TABLE notify_task MODIFY COLUMN parameter_json VARCHAR(1024) NOT NULL COMMENT ''参数对象''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS delivery_task (
    id INT(11) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    team_id VARCHAR(32) NOT NULL COMMENT '拼单组队ID',
    out_trade_no VARCHAR(32) NOT NULL COMMENT '外部交易单号',
    delivery_count INT(8) NOT NULL DEFAULT 0 COMMENT '发货次数',
    delivery_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT '发货状态；0待处理、1完成',
    delivery_msg VARCHAR(128) DEFAULT NULL COMMENT '发货备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uq_out_trade_no (out_trade_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模拟发货任务表';
