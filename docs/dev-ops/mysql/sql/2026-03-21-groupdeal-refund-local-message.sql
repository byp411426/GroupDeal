CREATE TABLE IF NOT EXISTS group_buy_refund_local_message
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    message_id      VARCHAR(64)     NOT NULL COMMENT '消息ID',
    user_id         VARCHAR(64)     NOT NULL COMMENT '用户ID',
    out_trade_no    VARCHAR(64)     NOT NULL COMMENT '外部交易单号',
    message_type    VARCHAR(32)     NOT NULL COMMENT '消息类型',
    message_status  TINYINT         NOT NULL DEFAULT 0 COMMENT '消息状态 0初始 1已发送 2已消费 3失败',
    message_body    TEXT            NOT NULL COMMENT '消息体JSON',
    retry_count     INT             NOT NULL DEFAULT 0 COMMENT '重试次数',
    next_retry_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下次重试时间',
    error_msg       VARCHAR(256)             DEFAULT NULL COMMENT '错误信息',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_id (message_id),
    KEY idx_out_trade_no (out_trade_no),
    KEY idx_retry (message_type, message_status, next_retry_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='拼团退款本地消息表';

CREATE TABLE IF NOT EXISTS group_buy_refund_approval
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    approval_id     VARCHAR(64)     NOT NULL COMMENT '审批单ID',
    user_id         VARCHAR(64)     NOT NULL COMMENT '用户ID',
    out_trade_no    VARCHAR(64)     NOT NULL COMMENT '外部交易单号',
    order_id        VARCHAR(32)     NOT NULL COMMENT '订单ID',
    refund_scene    VARCHAR(32)     NOT NULL COMMENT '退单场景',
    approval_status TINYINT         NOT NULL DEFAULT 0 COMMENT '审批状态 0待审核 1已通过 2已驳回',
    refund_reason   VARCHAR(256)             DEFAULT NULL COMMENT '退单原因',
    approver        VARCHAR(64)              DEFAULT NULL COMMENT '审批人',
    approval_note   VARCHAR(256)             DEFAULT NULL COMMENT '审批备注',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_out_trade_no (out_trade_no),
    KEY idx_user_status (user_id, approval_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='已成团退单审批骨架表';
