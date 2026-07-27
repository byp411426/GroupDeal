CREATE TABLE IF NOT EXISTS refund_order_message (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    message_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    out_trade_no VARCHAR(64) NOT NULL,
    refund_scene VARCHAR(32) NOT NULL,
    message_body TEXT NOT NULL,
    status TINYINT NOT NULL DEFAULT 0,
    retry_count INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_message_id (message_id),
    KEY idx_out_trade_no (out_trade_no)
);

ALTER TABLE group_buy_order_list
    MODIFY COLUMN status INT NOT NULL COMMENT '0-初始锁定 1-已支付 2-已取消 3-退款中 4-已退款';
