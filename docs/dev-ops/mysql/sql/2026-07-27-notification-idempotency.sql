-- 交易生命周期消息幂等键：
-- 同一用户、同一通知类型、同一业务单号只允许一条通知。
-- MyBatis 使用 INSERT IGNORE，RabbitMQ 或定时任务重复执行时不会重复发站内信。

USE `group_buy_market`;

SET @index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'notification'
      AND index_name = 'uq_notification_biz'
);

SET @ddl = IF(
    @index_exists = 0,
    'ALTER TABLE notification ADD UNIQUE KEY uq_notification_biz (user_id, notification_type, biz_id)',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

