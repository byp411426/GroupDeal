# ************************************************************
# 社交系统 - 好友关系 + 通知中心 + 排行榜
# ************************************************************

USE `group_buy_market`;

# ------------------------------------------------------------
# 好友关系表（双向关系，每对好友一条记录）
# ------------------------------------------------------------
DROP TABLE IF EXISTS `friend`;
CREATE TABLE `friend` (
  `id` int(11) unsigned NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `user_id` varchar(64) NOT NULL COMMENT '用户ID',
  `friend_user_id` varchar(64) NOT NULL COMMENT '好友用户ID',
  `nickname` varchar(64) DEFAULT NULL COMMENT '好友昵称（冗余）',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态（0已删除、1正常）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_friend` (`user_id`, `friend_user_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_friend_user_id` (`friend_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='好友关系表';

# ------------------------------------------------------------
# 好友申请表
# ------------------------------------------------------------
DROP TABLE IF EXISTS `friend_request`;
CREATE TABLE `friend_request` (
  `id` int(11) unsigned NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `request_id` varchar(64) NOT NULL COMMENT '申请单号',
  `from_user_id` varchar(64) NOT NULL COMMENT '发起方用户ID',
  `to_user_id` varchar(64) NOT NULL COMMENT '接收方用户ID',
  `message` varchar(256) DEFAULT NULL COMMENT '验证消息',
  `status` tinyint(1) NOT NULL DEFAULT '0' COMMENT '状态（0待处理、1已同意、2已拒绝、3已过期）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_request_id` (`request_id`),
  KEY `idx_to_user_status` (`to_user_id`, `status`),
  KEY `idx_from_user` (`from_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='好友申请表';

# ------------------------------------------------------------
# 通知消息表（站内信）
# ------------------------------------------------------------
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id` int(11) unsigned NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `notification_id` varchar(64) NOT NULL COMMENT '通知ID',
  `user_id` varchar(64) NOT NULL COMMENT '接收用户ID',
  `title` varchar(128) NOT NULL COMMENT '通知标题',
  `content` varchar(1024) NOT NULL COMMENT '通知内容',
  `notification_type` varchar(32) NOT NULL COMMENT '通知类型（FRIEND_REQUEST/TEAM_SUCCESS/REFUND_RESULT/SYSTEM/LOTTERY等）',
  `biz_id` varchar(128) DEFAULT NULL COMMENT '关联业务ID',
  `is_read` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已读（0未读、1已读）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_notification_id` (`notification_id`),
  KEY `idx_user_read` (`user_id`, `is_read`),
  KEY `idx_user_type` (`user_id`, `notification_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知表';

# ------------------------------------------------------------
# 用户统计数据表（用于排行榜）
# ------------------------------------------------------------
DROP TABLE IF EXISTS `user_stats`;
CREATE TABLE `user_stats` (
  `id` int(11) unsigned NOT NULL AUTO_INCREMENT COMMENT '自增ID',
  `user_id` varchar(64) NOT NULL COMMENT '用户ID',
  `total_group_buy_count` int(11) NOT NULL DEFAULT '0' COMMENT '拼团成功次数',
  `total_group_buy_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '拼团总金额',
  `total_invite_count` int(11) NOT NULL DEFAULT '0' COMMENT '邀请好友次数',
  `total_friend_count` int(11) NOT NULL DEFAULT '0' COMMENT '好友总数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户统计数据表';

# 初始化已有用户的统计记录
INSERT INTO `user_stats` (`user_id`) VALUES
    ('xiaofuge'), ('liergou'), ('xfg01'), ('xfg02'), ('xfg03'),
    ('xfg04'), ('xfg05'), ('xfg06'), ('xfg07'), ('xfg08'), ('xfg09')
ON DUPLICATE KEY UPDATE `update_time` = NOW();
