-- 邀请助力记录表
CREATE TABLE IF NOT EXISTS `invite_assist_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '自增ID',
    `record_id` VARCHAR(64) NOT NULL COMMENT '记录ID（雪花算法）',
    `inviter_user_id` VARCHAR(64) NOT NULL COMMENT '邀请人用户ID',
    `invitee_user_id` VARCHAR(64) NOT NULL COMMENT '被邀请人用户ID',
    `team_id` VARCHAR(64) NOT NULL COMMENT '拼团组队ID',
    `activity_id` BIGINT DEFAULT NULL COMMENT '活动ID',
    `user_type` VARCHAR(32) NOT NULL COMMENT '用户类型：NEW_USER/OLD_USER/VIP_USER',
    `reward_points` INT NOT NULL DEFAULT 0 COMMENT '助力奖励积分',
    `status` VARCHAR(32) NOT NULL DEFAULT 'SUCCESS' COMMENT '助力状态：SUCCESS/DUPLICATE/FAILED',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_record_id` (`record_id`),
    UNIQUE KEY `uk_inviter_invitee_team` (`inviter_user_id`, `invitee_user_id`, `team_id`),
    KEY `idx_inviter_user_id` (`inviter_user_id`),
    KEY `idx_team_id` (`team_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邀请助力记录表';
