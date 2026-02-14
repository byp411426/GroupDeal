-- 修改team_id字段长度以支持雪花算法生成的19位ID

ALTER TABLE `group_buy_order` MODIFY COLUMN `team_id` varchar(20) NOT NULL COMMENT '拼单组队ID';

ALTER TABLE `group_buy_order_list` MODIFY COLUMN `team_id` varchar(20) NOT NULL COMMENT '拼单组队ID';

ALTER TABLE `notify_task` MODIFY COLUMN `team_id` varchar(20) NOT NULL COMMENT '拼单组队ID';
